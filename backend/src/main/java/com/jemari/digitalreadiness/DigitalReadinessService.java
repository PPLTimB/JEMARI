
package com.jemari.digitalreadiness;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.digitalreadiness.dto.DigitalReadinessAnswerRequest;
import com.jemari.digitalreadiness.dto.DigitalReadinessAssessmentRequest;
import com.jemari.digitalreadiness.dto.DigitalReadinessAssessmentResponse;
import com.jemari.digitalreadiness.dto.DigitalReadinessQuestionResponse;
import com.jemari.digitalreadiness.entity.DigitalReadinessAnswer;
import com.jemari.digitalreadiness.entity.DigitalReadinessAssessment;
import com.jemari.digitalreadiness.repository.DigitalReadinessAssessmentRepository;
import com.jemari.umkm.UmkmProfile;
import com.jemari.umkm.UmkmProfileRepository;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DigitalReadinessService {

    private final DigitalReadinessAssessmentRepository assessmentRepository;
    private final UmkmProfileRepository umkmProfileRepository;
    private final EntityManager entityManager;

    public DigitalReadinessService(
            DigitalReadinessAssessmentRepository assessmentRepository,
            UmkmProfileRepository umkmProfileRepository,
            EntityManager entityManager) {

        this.assessmentRepository = assessmentRepository;
        this.umkmProfileRepository = umkmProfileRepository;
        this.entityManager = entityManager;
    }

    // ==========================================
    // DAFTAR PERTANYAAN KESIAPAN DIGITAL
    // ==========================================

    @Transactional(readOnly = true)
    public List<DigitalReadinessQuestionResponse> getQuestions() {

        List<DigitalReadinessQuestionResponse> questions = new ArrayList<>();

        List<DigitalReadinessQuestionResponse.Option> options = List.of(
                new DigitalReadinessQuestionResponse.Option("Belum dilakukan", 0),
                new DigitalReadinessQuestionResponse.Option("Mulai dilakukan", 1),
                new DigitalReadinessQuestionResponse.Option("Sudah dilakukan sebagian", 2),
                new DigitalReadinessQuestionResponse.Option("Sudah dilakukan secara konsisten", 3)
        );

        // Aspek 1: Penggunaan Teknologi Digital

        questions.add(new DigitalReadinessQuestionResponse(
                "DR001",
                "Penggunaan Teknologi Digital",
                "Apakah usaha Anda menggunakan smartphone atau komputer untuk membantu kegiatan usaha?",
                options
        ));

        questions.add(new DigitalReadinessQuestionResponse(
                "DR002",
                "Penggunaan Teknologi Digital",
                "Apakah usaha Anda menggunakan internet untuk mendukung kegiatan operasional?",
                options
        ));

        questions.add(new DigitalReadinessQuestionResponse(
                "DR003",
                "Penggunaan Teknologi Digital",
                "Apakah Anda menggunakan aplikasi digital untuk membantu mengelola kegiatan usaha?",
                options
        ));

        // Aspek 2: Pemasaran Digital

        questions.add(new DigitalReadinessQuestionResponse(
                "DR004",
                "Pemasaran Digital",
                "Apakah usaha Anda menggunakan media sosial untuk mempromosikan produk?",
                options
        ));

        questions.add(new DigitalReadinessQuestionResponse(
                "DR005",
                "Pemasaran Digital",
                "Apakah usaha Anda memasarkan produk melalui marketplace atau platform penjualan online?",
                options
        ));

        questions.add(new DigitalReadinessQuestionResponse(
                "DR006",
                "Pemasaran Digital",
                "Apakah usaha Anda rutin memperbarui informasi dan foto produk melalui platform digital?",
                options
        ));

        // Aspek 3: Transaksi dan Pembayaran Digital

        questions.add(new DigitalReadinessQuestionResponse(
                "DR007",
                "Transaksi dan Pembayaran Digital",
                "Apakah usaha Anda menyediakan pembayaran digital seperti QRIS atau transfer bank?",
                options
        ));

        questions.add(new DigitalReadinessQuestionResponse(
                "DR008",
                "Transaksi dan Pembayaran Digital",
                "Apakah usaha Anda menerima pesanan atau transaksi melalui platform online?",
                options
        ));

        questions.add(new DigitalReadinessQuestionResponse(
                "DR009",
                "Transaksi dan Pembayaran Digital",
                "Apakah usaha Anda menggunakan bukti transaksi digital untuk mencatat pembayaran pelanggan?",
                options
        ));

        // Aspek 4: Pengelolaan Operasional Digital

        questions.add(new DigitalReadinessQuestionResponse(
                "DR010",
                "Pengelolaan Operasional Digital",
                "Apakah Anda menggunakan aplikasi atau spreadsheet untuk mencatat pemasukan dan pengeluaran usaha?",
                options
        ));

        questions.add(new DigitalReadinessQuestionResponse(
                "DR011",
                "Pengelolaan Operasional Digital",
                "Apakah Anda menggunakan alat digital untuk mencatat dan memantau stok barang?",
                options
        ));

        questions.add(new DigitalReadinessQuestionResponse(
                "DR012",
                "Pengelolaan Operasional Digital",
                "Apakah Anda menggunakan data penjualan untuk mengevaluasi perkembangan usaha?",
                options
        ));

        // Aspek 5: Sumber Daya Manusia dan Literasi Digital

        questions.add(new DigitalReadinessQuestionResponse(
                "DR013",
                "Sumber Daya Manusia dan Literasi Digital",
                "Apakah Anda memahami cara menggunakan aplikasi digital untuk mendukung usaha?",
                options
        ));

        questions.add(new DigitalReadinessQuestionResponse(
                "DR014",
                "Sumber Daya Manusia dan Literasi Digital",
                "Apakah Anda atau karyawan pernah mengikuti pelatihan terkait penggunaan teknologi digital?",
                options
        ));

        questions.add(new DigitalReadinessQuestionResponse(
                "DR015",
                "Sumber Daya Manusia dan Literasi Digital",
                "Apakah Anda memahami cara menjaga keamanan akun dan data usaha secara digital?",
                options
        ));

        return questions;
    }

    // ==========================================
    // MENYIMPAN DAN MEMPERBARUI PENILAIAN
    // ==========================================

    @Transactional
    public DigitalReadinessAssessmentResponse submitAssessment(
            Long userId,
            DigitalReadinessAssessmentRequest request) {

        UmkmProfile profile = findActiveProfile(userId);

        validateAnswers(request);

        DigitalReadinessAssessment assessment =
                assessmentRepository.findByUmkmProfileId(profile.getId())
                        .orElseGet(() -> {
                            DigitalReadinessAssessment newAssessment =
                                    new DigitalReadinessAssessment();
                            newAssessment.setUmkmProfile(profile);
                            return newAssessment;
                        });

        // Hapus jawaban sebelumnya jika melakukan pembaruan.
        assessment.clearAnswers();

        // Pastikan penghapusan dijalankan sebelum menyimpan jawaban baru.
        entityManager.flush();

        // Hitung skor berdasarkan seluruh jawaban.
        int rawScore = calculateRawScore(request);

        // Konversi skor menjadi persentase.
        BigDecimal percentage = BigDecimal.valueOf(rawScore)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(45), 2, RoundingMode.HALF_UP);

        for (DigitalReadinessAnswerRequest answerRequest : request.getAnswers()) {

            DigitalReadinessAnswer answer = new DigitalReadinessAnswer();

            String answerValue = answerRequest.getAnswerValue().trim();

            answer.setQuestionCode(answerRequest.getQuestionCode().trim());
            answer.setAnswerValue(answerValue);
            answer.setAnswerScore(getAnswerScore(answerValue));

            assessment.addAnswer(answer);
        }

        // Simpan hasil penilaian.
        assessment.setTotalScore(percentage);
        assessment.setReadinessLevel(determineReadinessLevel(percentage));
        assessment.setStatus("SUBMITTED");
        assessment.setAssessedAt(LocalDateTime.now());

        DigitalReadinessAssessment saved =
                assessmentRepository.save(assessment);

        return toResponse(saved);
    }

    // ==========================================
    // MELIHAT HASIL PENILAIAN
    // ==========================================

    @Transactional(readOnly = true)
    public DigitalReadinessAssessmentResponse getMyAssessment(Long userId) {

        UmkmProfile profile = findActiveProfile(userId);

        DigitalReadinessAssessment assessment =
                assessmentRepository.findByUmkmProfileId(profile.getId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Penilaian kesiapan digital belum tersedia"
                        ));

        return toResponse(assessment);
    }

    // ==========================================
    // RESET PENILAIAN
    // ==========================================

    @Transactional
    public DigitalReadinessAssessmentResponse resetAssessment(Long userId) {

        UmkmProfile profile = findActiveProfile(userId);

        DigitalReadinessAssessment assessment =
                assessmentRepository.findByUmkmProfileId(profile.getId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Penilaian kesiapan digital belum tersedia"
                        ));

        // Hapus seluruh jawaban.
        assessment.clearAnswers();

        // Jalankan penghapusan jawaban lama.
        entityManager.flush();

        // Kembalikan data penilaian ke kondisi awal.
        assessment.setTotalScore(null);
        assessment.setReadinessLevel(null);
        assessment.setStatus("NOT_STARTED");
        assessment.setAssessedAt(null);

        return toResponse(assessmentRepository.save(assessment));
    }

    // ==========================================
    // VALIDASI PROFIL UMKM
    // ==========================================

    private UmkmProfile findActiveProfile(Long userId) {

        return umkmProfileRepository.findByUserId(userId)
                .filter(UmkmProfile::isActive)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Profil usaha belum dibuat"
                ));
    }

    // ==========================================
    // VALIDASI JAWABAN
    // ==========================================

    private void validateAnswers(DigitalReadinessAssessmentRequest request) {

        if (request == null || request.getAnswers() == null
                || request.getAnswers().size() != 15) {

            throw new AppException(
                    "Semua 15 pertanyaan wajib dijawab",
                    HttpStatus.BAD_REQUEST
            );
        }

        Set<String> validQuestionCodes = Set.of(
                "DR001", "DR002", "DR003",
                "DR004", "DR005", "DR006",
                "DR007", "DR008", "DR009",
                "DR010", "DR011", "DR012",
                "DR013", "DR014", "DR015"
        );

        Set<String> questionCodes = new HashSet<>();

        for (DigitalReadinessAnswerRequest answer : request.getAnswers()) {

            if (answer == null
                    || answer.getQuestionCode() == null
                    || answer.getQuestionCode().isBlank()
                    || answer.getAnswerValue() == null
                    || answer.getAnswerValue().isBlank()) {

                throw new AppException(
                        "Kode pertanyaan dan jawaban wajib diisi",
                        HttpStatus.BAD_REQUEST
                );
            }

            String code = answer.getQuestionCode().trim();
            String value = answer.getAnswerValue().trim();

            // Pastikan kode pertanyaan terdaftar.
            if (!validQuestionCodes.contains(code)) {

                throw new AppException(
                        "Kode pertanyaan tidak valid: " + code,
                        HttpStatus.BAD_REQUEST
                );
            }

            // Pastikan tidak ada pertanyaan yang dikirim dua kali.
            if (!questionCodes.add(code)) {

                throw new AppException(
                        "Kode pertanyaan tidak boleh duplikat: " + code,
                        HttpStatus.BAD_REQUEST
                );
            }

            // Pastikan pilihan jawaban sesuai dengan pilihan yang tersedia.
            getAnswerScore(value);
        }
    }

    // ==========================================
    // MENGHITUNG SKOR JAWABAN
    // ==========================================

    private int getAnswerScore(String answerValue) {

        Map<String, Integer> scoring = Map.of(
                "Belum dilakukan", 0,
                "Mulai dilakukan", 1,
                "Sudah dilakukan sebagian", 2,
                "Sudah dilakukan secara konsisten", 3
        );

        Integer score = scoring.get(answerValue);

        if (score == null) {

            throw new AppException(
                    "Pilihan jawaban tidak valid: " + answerValue,
                    HttpStatus.BAD_REQUEST
            );
        }

        return score;
    }

    // ==========================================
    // MENGHITUNG TOTAL SKOR
    // ==========================================

    private int calculateRawScore(DigitalReadinessAssessmentRequest request) {

        int totalScore = 0;

        for (DigitalReadinessAnswerRequest answer : request.getAnswers()) {

            totalScore += getAnswerScore(answer.getAnswerValue().trim());
        }

        return totalScore;
    }

    // ==========================================
    // MENENTUKAN TINGKAT KESIAPAN DIGITAL
    // ==========================================

    private String determineReadinessLevel(BigDecimal percentage) {

        if (percentage.compareTo(BigDecimal.valueOf(25)) <= 0) {
            return "Pemula";

        } else if (percentage.compareTo(BigDecimal.valueOf(50)) <= 0) {
            return "Berkembang";

        } else if (percentage.compareTo(BigDecimal.valueOf(75)) <= 0) {
            return "Menengah";

        } else {
            return "Mahir Digital";
        }
    }

    // ==========================================
    // KONVERSI ENTITY KE RESPONSE
    // ==========================================

    private DigitalReadinessAssessmentResponse toResponse(
            DigitalReadinessAssessment assessment) {

        DigitalReadinessAssessmentResponse response =
                new DigitalReadinessAssessmentResponse();

        response.setId(assessment.getId());
        response.setTotalScore(assessment.getTotalScore());
        response.setReadinessLevel(assessment.getReadinessLevel());
        response.setStatus(assessment.getStatus());
        response.setAssessedAt(assessment.getAssessedAt());

        List<DigitalReadinessAnswerRequest> answers =
                assessment.getAnswers().stream()
                        .map(answer -> {

                            DigitalReadinessAnswerRequest item =
                                    new DigitalReadinessAnswerRequest();

                            item.setQuestionCode(answer.getQuestionCode());
                            item.setAnswerValue(answer.getAnswerValue());

                            return item;
                        })
                        .toList();

        response.setAnswers(answers);

        return response;
    }
}
