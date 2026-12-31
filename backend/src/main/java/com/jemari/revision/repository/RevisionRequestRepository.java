package com.jemari.revision.repository;

import com.jemari.revision.entity.RevisionRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * Repository JPA untuk entitas {@link RevisionRequest}.
 */
@Repository
public interface RevisionRequestRepository extends JpaRepository<RevisionRequest, Long> {

    /**
     * Mengambil seluruh permintaan revisi pada suatu pesanan dari yang terbaru.
     */
    List<RevisionRequest> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    @Query("""
            SELECT r.orderId, COUNT(r)
            FROM RevisionRequest r
            WHERE r.orderId IN :orderIds
              AND r.status = com.jemari.revision.entity.RevisionRequestStatus.SUBMITTED
            GROUP BY r.orderId
            """)
    List<Object[]> countActiveByOrderIds(@Param("orderIds") Collection<Long> orderIds);
}
