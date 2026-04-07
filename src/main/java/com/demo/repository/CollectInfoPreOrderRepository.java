package com.demo.repository;

import com.demo.entity.CollectInfoPreOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

/**
 * Repository KHÔNG có @Modifying
 * → Hibernate sẽ: SELECT entities → em.remove() từng cái → Action Queue
 */
@Repository
public interface CollectInfoPreOrderRepository extends JpaRepository<CollectInfoPreOrder, Long> {

    CollectInfoPreOrder findFirstByUserIdOrderByCreatedAtDesc(Long userId);

    CollectInfoPreOrder findFirstByPreOrderIdOrderByCreatedAtDesc(String preOrderId);

    // KHÔNG có @Modifying → dùng Action Queue
    void deleteAllByUserIdAndCreatedAtLessThanEqual(Long userId, LocalDateTime time);

    // KHÔNG có @Modifying → dùng Action Queue
    void deleteAllByPreOrderIdAndCreatedAtLessThanEqual(String preOrderId, LocalDateTime time);
}
