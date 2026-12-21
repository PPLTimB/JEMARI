
package com.jemari.digitalreadiness;

import com.jemari.common.dto.ApiResponse;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.digitalreadiness.dto.DigitalReadinessAssessmentRequest;
import com.jemari.digitalreadiness.dto.DigitalReadinessAssessmentResponse;
import com.jemari.digitalreadiness.dto.DigitalReadinessQuestionResponse;
import com.jemari.user.User;
import com.jemari.user.UserRepository;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/digital-readiness")
@PreAuthorize("hasRole('UMKM')")
public class DigitalReadinessController {

    private final DigitalReadinessService digitalReadinessService;
    private final UserRepository userRepository;

    public DigitalReadinessController(
            DigitalReadinessService digitalReadinessService,
            UserRepository userRepository) {

        this.digitalReadinessService = digitalReadinessService;
        this.userRepository = userRepository;
    }

    // ==========================================
    // MENGAMBIL ID USER YANG SEDANG LOGIN
    // ==========================================

    private Long getCurrentUserId(Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pengguna tidak ditemukan"
                ));

        return user.getId();
    }

    // ==========================================
    // MENGAMBIL DAFTAR PERTANYAAN
    // ==========================================

    @GetMapping("/questions")
    public ResponseEntity<ApiResponse<List<DigitalReadinessQuestionResponse>>>
            getQuestions() {

        List<DigitalReadinessQuestionResponse> data =
                digitalReadinessService.getQuestions();

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Daftar pertanyaan berhasil ditemukan",
                        data
                )
        );
    }

    // ==========================================
    // MENYIMPAN PENILAIAN
    // ==========================================

    @PostMapping
    public ResponseEntity<ApiResponse<DigitalReadinessAssessmentResponse>>
            submitAssessment(
                    Authentication authentication,
                    @Valid @RequestBody DigitalReadinessAssessmentRequest request) {

        DigitalReadinessAssessmentResponse data =
                digitalReadinessService.submitAssessment(
                        getCurrentUserId(authentication),
                        request
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        "Penilaian kesiapan digital berhasil disimpan",
                        data
                ));
    }

    // ==========================================
    // MELIHAT PENILAIAN
    // ==========================================

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<DigitalReadinessAssessmentResponse>>
            getMyAssessment(Authentication authentication) {

        DigitalReadinessAssessmentResponse data =
                digitalReadinessService.getMyAssessment(
                        getCurrentUserId(authentication)
                );

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Penilaian kesiapan digital ditemukan",
                        data
                )
        );
    }

    // ==========================================
    // MEMPERBARUI PENILAIAN
    // ==========================================

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<DigitalReadinessAssessmentResponse>>
            updateMyAssessment(
                    Authentication authentication,
                    @Valid @RequestBody DigitalReadinessAssessmentRequest request) {

        DigitalReadinessAssessmentResponse data =
                digitalReadinessService.submitAssessment(
                        getCurrentUserId(authentication),
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Penilaian kesiapan digital berhasil diperbarui",
                        data
                )
        );
    }

    // ==========================================
    // MEReset PENILAIAN
    // ==========================================

    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<DigitalReadinessAssessmentResponse>>
            resetMyAssessment(Authentication authentication) {

        DigitalReadinessAssessmentResponse data =
                digitalReadinessService.resetAssessment(
                        getCurrentUserId(authentication)
                );

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Penilaian kesiapan digital berhasil direset",
                        data
                )
        );
    }
}
