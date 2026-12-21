package com.jemari.request.controller;

import com.jemari.common.dto.ApiResponse;
import com.jemari.request.dto.AnswerClarificationQuestionDto;
import com.jemari.request.dto.ClarificationQuestionResponse;
import com.jemari.request.dto.CreateClarificationQuestionDto;
import com.jemari.request.dto.UpdateClarificationQuestionDto;
import com.jemari.request.service.ClarificationQuestionService;
import com.jemari.user.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/requests/{requestId}/questions")
public class ClarificationQuestionController {

    private final ClarificationQuestionService clarificationQuestionService;

    public ClarificationQuestionController(ClarificationQuestionService clarificationQuestionService) {
        this.clarificationQuestionService = clarificationQuestionService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ClarificationQuestionResponse>>> getQuestions(
            @PathVariable Long requestId) {
        List<ClarificationQuestionResponse> list = clarificationQuestionService.getQuestionsByRequestId(requestId);
        return ResponseEntity.ok(ApiResponse.ok("Daftar pertanyaan klarifikasi berhasil dimuat", list));
    }

    @PostMapping
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<ClarificationQuestionResponse>> askQuestion(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long requestId,
            @Valid @RequestBody CreateClarificationQuestionDto dto) {
        ClarificationQuestionResponse response = clarificationQuestionService.askQuestion(principal.getId(), requestId, dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Pertanyaan klarifikasi berhasil diajukan", response));
    }

    @RequestMapping(value = "/{questionId}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<ClarificationQuestionResponse>> updateQuestion(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long requestId,
            @PathVariable Long questionId,
            @Valid @RequestBody UpdateClarificationQuestionDto dto) {
        ClarificationQuestionResponse response = clarificationQuestionService.updateQuestion(
                principal.getId(), requestId, questionId, dto);
        return ResponseEntity.ok(ApiResponse.ok("Pertanyaan klarifikasi berhasil diperbarui", response));
    }

    @DeleteMapping("/{questionId}")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<Void>> deleteQuestion(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long requestId,
            @PathVariable Long questionId) {
        clarificationQuestionService.deleteQuestion(principal.getId(), requestId, questionId);
        return ResponseEntity.ok(ApiResponse.ok("Pertanyaan klarifikasi berhasil dihapus", null));
    }

    @RequestMapping(value = "/{questionId}/answer", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @PreAuthorize("hasRole('UMKM')")
    public ResponseEntity<ApiResponse<ClarificationQuestionResponse>> answerQuestion(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long requestId,
            @PathVariable Long questionId,
            @Valid @RequestBody AnswerClarificationQuestionDto dto) {
        ClarificationQuestionResponse response = clarificationQuestionService.answerQuestion(
                principal.getId(), requestId, questionId, dto);
        return ResponseEntity.ok(ApiResponse.ok("Jawaban klarifikasi berhasil dikirim", response));
    }
}
