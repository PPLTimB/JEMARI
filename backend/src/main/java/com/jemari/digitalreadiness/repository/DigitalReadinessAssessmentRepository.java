
package com.jemari.digitalreadiness.repository;

import com.jemari.digitalreadiness.entity.DigitalReadinessAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DigitalReadinessAssessmentRepository
        extends JpaRepository<DigitalReadinessAssessment, Long> {

    Optional<DigitalReadinessAssessment> findByUmkmProfileId(Long umkmProfileId);

    boolean existsByUmkmProfileId(Long umkmProfileId);
}
