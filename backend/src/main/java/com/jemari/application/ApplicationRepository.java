
package com.jemari.application;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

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
}