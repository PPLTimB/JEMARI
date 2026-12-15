package com.jemari.revision.repository;

import com.jemari.revision.entity.RevisionRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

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
}
