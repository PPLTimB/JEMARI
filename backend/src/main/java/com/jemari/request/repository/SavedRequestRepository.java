package com.jemari.request.repository;

import com.jemari.request.entity.SavedRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SavedRequestRepository extends JpaRepository<SavedRequest, Long> {

    Optional<SavedRequest> findByFreelancerProfileIdAndRequestId(Long freelancerProfileId, Long requestId);

    boolean existsByFreelancerProfileIdAndRequestId(Long freelancerProfileId, Long requestId);

    List<SavedRequest> findByFreelancerProfileIdAndRequestActiveTrueOrderByCreatedAtDesc(Long freelancerProfileId);

    List<SavedRequest> findByFreelancerProfileIdAndRequestIdIn(Long freelancerProfileId, Collection<Long> requestIds);
}
