# Hibernate Action Queue Demo
## Spring Boot 2.4.3 | Java 8 | PostgreSQL 12.5

Demo thực tế sự khác biệt giữa có và không có `@Modifying` trong Spring Data JPA.

---

## Cấu trúc project

```
src/main/java/com/demo/
├── HibernateDemoApplication.java
├── entity/
│   └── CollectInfoPreOrder.java
├── repository/
│   ├── CollectInfoPreOrderRepository.java      ← KHÔNG có @Modifying
│   └── CollectInfoPreOrderRepositoryV2.java    ← CÓ @Modifying
├── service/
│   └── DemoService.java
└── runner/
    └── DemoRunner.java                          ← Chạy demo khi startup
```

---

## Setup

### 1. Tạo database PostgreSQL

```sql
CREATE DATABASE demo_db;
```

### 2. Cấu hình kết nối

Sửa `application.properties`:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/demo_db
spring.datasource.username=postgres
spring.datasource.password=postgres
```

### 3. Chạy project

```bash
mvn spring-boot:run
```

---

## Data setup (tự động khi chạy)

```
id=1  userId=1  preOrderId=PRE001  createdAt=5 phút trước  ← bị xóa (match cả 2 query)
id=2  userId=1  preOrderId=PRE002  createdAt=5 phút trước  ← bị xóa (match userId)
id=3  userId=2  preOrderId=PRE001  createdAt=5 phút trước  ← bị xóa (match preOrderId)
id=4  userId=1  preOrderId=PRE001  createdAt=bây giờ       ← giữ lại (mới hơn 30s)
```

Record `id=1` bị match bởi CẢ HAI query → là nguyên nhân gây duplicate DELETE.

---

## Log expected

### CASE 2: CÓ @Modifying (chạy trước, không lỗi)

```
╔══════════════════════════════════════════════════════╗
║   CASE 2: CÓ @Modifying                             ║
╚══════════════════════════════════════════════════════╝

>>> [STEP 1] deleteAllByUserIdAndCreatedAtLessThanEqual

# Bulk DELETE trực tiếp - KHÔNG có SELECT trước
Hibernate: delete from collect_info_preorder
           where user_id=? and created_at<=?
BasicBinder: binding [1] as [BIGINT] - [1]
BasicBinder: binding [2] as [TIMESTAMP] - [...]

# clearAutomatically=true → cache cleared, KHÔNG có ActionQueue log

>>> [STEP 2] deleteAllByPreOrderIdAndCreatedAtLessThanEqual

# Bulk DELETE trực tiếp - KHÔNG có SELECT trước
Hibernate: delete from collect_info_preorder
           where pre_order_id=? and created_at<=?
BasicBinder: binding [1] as [VARCHAR] - [PRE001]

>>> [STEP 3] findFirstByUserIdOrderByCreatedAtDesc

# Không có autoFlush (queue trống)
# Query thẳng xuống DB
Hibernate: select ... from collect_info_preorder
           where user_id=? order by created_at desc limit 1

✅ CASE 2 (@Modifying) hoàn thành KHÔNG có lỗi
```

---

### CASE 1: KHÔNG có @Modifying (crash)

```
╔══════════════════════════════════════════════════════╗
║   CASE 1: KHÔNG có @Modifying                       ║
╚══════════════════════════════════════════════════════╝

>>> [STEP 1] deleteAllByUserIdAndCreatedAtLessThanEqual

# SELECT TRƯỚC để load entities
Hibernate: select ... from collect_info_preorder
           where user_id=? and created_at<=?

# Load vào Persistence Context
StatefulPersistenceContext: Initializing entity [CollectInfoPreOrder#1]
StatefulPersistenceContext: Initializing entity [CollectInfoPreOrder#2]

# Queue DELETE actions - CHƯA chạy SQL DELETE
ActionQueue: Adding action: EntityDeleteAction [CollectInfoPreOrder#1]
ActionQueue: Adding action: EntityDeleteAction [CollectInfoPreOrder#2]

>>> [STEP 2] deleteAllByPreOrderIdAndCreatedAtLessThanEqual

# SELECT TRƯỚC để load entities
Hibernate: select ... from collect_info_preorder
           where pre_order_id=? and created_at<=?

# id=1 đã trong cache → dùng lại → em.remove() lần 2 → DUPLICATE!
StatefulPersistenceContext: Entity already exists [CollectInfoPreOrder#1]
ActionQueue: Adding action: EntityDeleteAction [CollectInfoPreOrder#1]  ← DUPLICATE
ActionQueue: Adding action: EntityDeleteAction [CollectInfoPreOrder#3]

>>> [STEP 3] findFirstByUserIdOrderByCreatedAtDesc
# Hibernate thấy SELECT sắp chạy trên table collect_info_preorder
# Có pending actions trên table này → autoFlush!

DefaultAutoFlushEventListener: auto-flush: flushing 4 deletions

# Execute batch:
AbstractBatchImpl: Executing batch size: 4
Hibernate: delete from collect_info_preorder where id=?
  → id=1: 1 row OK ✓
  → id=2: 1 row OK ✓
  → id=1: 0 row ← DUPLICATE! record đã xóa rồi
  → BatchingBatch: expected=1, actual=0

❌ CRASH: StaleStateException / ObjectOptimisticLockingFailureException
```

---

## Điểm khác biệt cốt lõi

| | KHÔNG @Modifying | CÓ @Modifying |
|---|---|---|
| SQL đầu tiên | `SELECT` để load | `DELETE` bulk |
| Action Queue | Có pending actions | Không có |
| Duplicate risk | Cao (entity match nhiều query) | Không có |
| autoFlush | Trigger trước SELECT | Không trigger (queue trống) |
| Cache sau delete | Stale (còn entities cũ) | Cleared |
| Result | `StaleStateException` | Thành công |

