
package com.jemari.digitalreadiness.repository;

import com.jemari.digitalreadiness.entity.DigitalReadinessAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DigitalReadinessAnswerRepository
        extends JpaRepository<DigitalReadinessAnswer, Long> {

    List<DigitalReadinessAnswer> findAllByAssessmentId(Long assessmentId);

    Optional<DigitalReadinessAnswer> findByAssessmentIdAndQuestionCode(
            Long assessmentId,
            String questionCode
    );

    void deleteAllByAssessmentId(Long assessmentId);
}
