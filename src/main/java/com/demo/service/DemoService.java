package com.demo.service;

import com.demo.entity.CollectInfoPreOrder;
import com.demo.repository.CollectInfoPreOrderRepository;
import com.demo.repository.CollectInfoPreOrderRepositoryV2;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DemoService {

    private final CollectInfoPreOrderRepository repositoryWithoutModifying;
    private final CollectInfoPreOrderRepositoryV2 repositoryWithModifying;

    // =========================================================
    // SEED DATA
    // =========================================================

    @Transactional
    public void seedData() {
        repositoryWithoutModifying.deleteAll();

        LocalDateTime old = LocalDateTime.now().minusMinutes(5); // cũ hơn 30s → sẽ bị xóa
        LocalDateTime recent = LocalDateTime.now();              // mới → giữ lại

        // user_id=1, pre_order_id="PRE001" → trùng nhau ở cả 2 query
        repositoryWithoutModifying.save(CollectInfoPreOrder.builder()
                .userId(1L).preOrderId("PRE001").signed(0).createdAt(old).build());

        // user_id=1, pre_order_id="PRE002" → chỉ match userId
        repositoryWithoutModifying.save(CollectInfoPreOrder.builder()
                .userId(1L).preOrderId("PRE002").signed(0).createdAt(old).build());

        // user_id=2, pre_order_id="PRE001" → chỉ match preOrderId
        repositoryWithoutModifying.save(CollectInfoPreOrder.builder()
                .userId(2L).preOrderId("PRE001").signed(0).createdAt(old).build());

        // user_id=1, pre_order_id="PRE001" → record mới, KHÔNG bị xóa
        repositoryWithoutModifying.save(CollectInfoPreOrder.builder()
                .userId(1L).preOrderId("PRE001").signed(0).createdAt(recent).build());

        List<CollectInfoPreOrder> all = repositoryWithoutModifying.findAll();
        log.info("=== Seed {} records ===", all.size());
        all.forEach(r -> log.info("  id={}, userId={}, preOrderId={}, createdAt={}",
                r.getId(), r.getUserId(), r.getPreOrderId(), r.getCreatedAt()));
    }

    // =========================================================
    // CASE 1: KHÔNG có @Modifying → sẽ crash
    // =========================================================

    @Transactional
    public void demoWithoutModifying(Long userId, String preOrderId) {
        log.info("");
        log.info("╔══════════════════════════════════════════════════════╗");
        log.info("║   CASE 1: KHÔNG có @Modifying                       ║");
        log.info("║   Expected: StaleStateException khi findFirstBy...  ║");
        log.info("╚══════════════════════════════════════════════════════╝");

        LocalDateTime time = LocalDateTime.now().minusSeconds(30);
         // user_id=1, pre_order_id="PRE001" → trùng nhau ở cả 2 query
        CollectInfoPreOrder pre003 = CollectInfoPreOrder.builder()
            .userId(3L).preOrderId("PRE003").signed(0).createdAt(LocalDateTime.now()).build();
        repositoryWithoutModifying.save(pre003);
        log.info(">>> [STEP -01] repositoryWithoutModifying.save(({}, {})", userId, time);
        pre003.setModifiedAt( LocalDateTime.now().minusMinutes(5));
        repositoryWithoutModifying.save(pre003);
        log.info(">>> [STEP -02] repositoryWithoutModifying.save(({}, {})", userId, time);
//        log.info(">>> [STEP 1] deleteAllByUserIdAndCreatedAtLessThanEqual({}, {})", userId, time);
//        repositoryWithoutModifying.deleteAllByUserIdAndCreatedAtLessThanEqual(userId, time);
//        log.info(">>> [STEP 1] DONE - Action Queue đang giữ pending DELETEs");
//
//        log.info(">>> [STEP 2] deleteAllByPreOrderIdAndCreatedAtLessThanEqual({}, {})", preOrderId, time);
//        repositoryWithoutModifying.deleteAllByPreOrderIdAndCreatedAtLessThanEqual(preOrderId, time);
//        log.info(">>> [STEP 2] DONE - Action Queue có thể có DUPLICATE DELETE");
//
//        log.info(">>> [STEP 3] findFirstByUserIdOrderByCreatedAtDesc({}) - sẽ trigger autoFlush!", userId);
        // autoFlush xảy ra ở đây → execute pending DELETEs → DUPLICATE → CRASH
        CollectInfoPreOrder result = repositoryWithoutModifying.findFirstByUserIdOrderByCreatedAtDesc(userId);
        log.info(">>> [STEP 3] Result: {}", result);
    }

    // =========================================================
    // CASE 2: CÓ @Modifying → hoạt động đúng
    // =========================================================

    @Transactional
    public void demoWithModifying(Long userId, String preOrderId) {
        log.info("");
        log.info("╔══════════════════════════════════════════════════════╗");
        log.info("║   CASE 2: CÓ @Modifying                             ║");
        log.info("║   Expected: Bulk DELETE → clear cache → SELECT OK   ║");
        log.info("╚══════════════════════════════════════════════════════╝");

        LocalDateTime time = LocalDateTime.now().minusSeconds(30);

        log.info(">>> [STEP 1] deleteAllByUserIdAndCreatedAtLessThanEqual({}, {})", userId, time);
        repositoryWithModifying.deleteAllByUserIdAndCreatedAtLessThanEqual(userId, time);
        log.info(">>> [STEP 1] DONE - Bulk DELETE đã chạy, cache cleared");

        log.info(">>> [STEP 2] deleteAllByPreOrderIdAndCreatedAtLessThanEqual({}, {})", preOrderId, time);
        repositoryWithModifying.deleteAllByPreOrderIdAndCreatedAtLessThanEqual(preOrderId, time);
        log.info(">>> [STEP 2] DONE - Bulk DELETE đã chạy, cache cleared");

        log.info(">>> [STEP 3] findFirstByUserIdOrderByCreatedAtDesc({}) - không có autoFlush issue", userId);
        CollectInfoPreOrder result = repositoryWithModifying.findFirstByUserIdOrderByCreatedAtDesc(userId);
        log.info(">>> [STEP 3] Result: id={}, userId={}, preOrderId={}",
                result != null ? result.getId() : "null",
                result != null ? result.getUserId() : "null",
                result != null ? result.getPreOrderId() : "null");
    }
}
