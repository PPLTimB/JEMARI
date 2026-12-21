package com.jemari.request.service;

import com.jemari.request.dto.AnswerClarificationQuestionDto;
import com.jemari.request.dto.ClarificationQuestionResponse;
import com.jemari.request.dto.CreateClarificationQuestionDto;
import com.jemari.request.dto.UpdateClarificationQuestionDto;

import java.util.List;

public interface ClarificationQuestionService {

    List<ClarificationQuestionResponse> getQuestionsByRequestId(Long requestId);

    ClarificationQuestionResponse askQuestion(Long userId, Long requestId, CreateClarificationQuestionDto dto);

    ClarificationQuestionResponse updateQuestion(Long userId, Long requestId, Long questionId, UpdateClarificationQuestionDto dto);

    void deleteQuestion(Long userId, Long requestId, Long questionId);

    ClarificationQuestionResponse answerQuestion(Long userId, Long requestId, Long questionId, AnswerClarificationQuestionDto dto);
}
