package com.jemari.request.repository;

import com.jemari.request.entity.ClarificationQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClarificationQuestionRepository extends JpaRepository<ClarificationQuestion, Long> {

    List<ClarificationQuestion> findByRequestIdOrderByCreatedAtAsc(Long requestId);

    Optional<ClarificationQuestion> findByIdAndRequestId(Long id, Long requestId);
}
