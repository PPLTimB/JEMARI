
package com.jemari.application;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByFreelancerProfileIdOrderByCreatedAtDesc(Long freelancerProfileId);

    Optional<Application> findByIdAndFreelancerProfileId(Long id, Long freelancerProfileId);

    Optional<Application> findByServiceRequestIdAndFreelancerProfileId(
            Long requestId, Long freelancerProfileId);

    List<Application> findByServiceRequestIdOrderByCreatedAtDesc(Long requestId);

    boolean existsByServiceRequestIdAndFreelancerProfileId(
            Long requestId, Long freelancerProfileId);

    @Query("""
            SELECT a.serviceRequest.id, a.status, COUNT(a)
            FROM Application a
            WHERE a.serviceRequest.id IN :requestIds
            GROUP BY a.serviceRequest.id, a.status
            """)
    List<Object[]> countByRequestIdsGroupByStatus(@Param("requestIds") Collection<Long> requestIds);
}