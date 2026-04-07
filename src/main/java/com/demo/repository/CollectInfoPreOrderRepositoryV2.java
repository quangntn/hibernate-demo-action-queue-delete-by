package com.demo.repository;

import com.demo.entity.CollectInfoPreOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Repository CÓ @Modifying
 * → Hibernate sẽ: bulk DELETE trực tiếp xuống DB, bypass Action Queue
 */
@Repository
public interface CollectInfoPreOrderRepositoryV2 extends JpaRepository<CollectInfoPreOrder, Long> {

    CollectInfoPreOrder findFirstByUserIdOrderByCreatedAtDesc(Long userId);

    CollectInfoPreOrder findFirstByPreOrderIdOrderByCreatedAtDesc(String preOrderId);

    // CÓ @Modifying → bulk SQL trực tiếp, clear cache sau khi xóa
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    void deleteAllByUserIdAndCreatedAtLessThanEqual(Long userId, LocalDateTime time);

    // CÓ @Modifying → bulk SQL trực tiếp, clear cache sau khi xóa
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    void deleteAllByPreOrderIdAndCreatedAtLessThanEqual(String preOrderId, LocalDateTime time);
}
