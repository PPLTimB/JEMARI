package com.jemari.request;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileService;
import com.jemari.request.dto.AnswerClarificationQuestionDto;
import com.jemari.request.dto.ClarificationQuestionResponse;
import com.jemari.request.dto.CreateClarificationQuestionDto;
import com.jemari.request.dto.UpdateClarificationQuestionDto;
import com.jemari.request.entity.ClarificationQuestion;
import com.jemari.request.repository.ClarificationQuestionRepository;
import com.jemari.request.service.DefaultClarificationQuestionService;
import com.jemari.umkm.BusinessScale;
import com.jemari.umkm.UmkmProfile;
import com.jemari.user.Role;
import com.jemari.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClarificationQuestionServiceTest {

    @Mock
    private ClarificationQuestionRepository clarificationQuestionRepository;

    @Mock
    private RequestService requestService;

    @Mock
    private FreelancerProfileService freelancerProfileService;

    @InjectMocks
    private DefaultClarificationQuestionService clarificationQuestionService;

    private User umkmOwnerUser;
    private User otherUmkmUser;
    private User freelancerUser;
    private User otherFreelancerUser;
    private UmkmProfile umkmProfile;
    private FreelancerProfile freelancerProfile;
    private FreelancerProfile otherFreelancerProfile;
    private ServiceRequest openRequest;
    private ServiceRequest closedRequest;
    private ClarificationQuestion unansweredQuestion;
    private ClarificationQuestion answeredQuestion;

    @BeforeEach
    void setUp() {
        umkmOwnerUser = new User();
        umkmOwnerUser.setId(10L);
        umkmOwnerUser.setEmail("umkm@jemari.com");
        umkmOwnerUser.setRole(Role.UMKM);
        umkmOwnerUser.setActive(true);

        otherUmkmUser = new User();
        otherUmkmUser.setId(11L);
        otherUmkmUser.setEmail("other-umkm@jemari.com");
        otherUmkmUser.setRole(Role.UMKM);
        otherUmkmUser.setActive(true);

        freelancerUser = new User();
        freelancerUser.setId(20L);
        freelancerUser.setEmail("freelancer@jemari.com");
        freelancerUser.setRole(Role.FREELANCER);
        freelancerUser.setActive(true);

        otherFreelancerUser = new User();
        otherFreelancerUser.setId(21L);
        otherFreelancerUser.setEmail("other-freelancer@jemari.com");
        otherFreelancerUser.setRole(Role.FREELANCER);
        otherFreelancerUser.setActive(true);

        umkmProfile = new UmkmProfile();
        umkmProfile.setUser(umkmOwnerUser);
        umkmProfile.setBusinessName("Toko Kue Ani");
        umkmProfile.setCategory("Kuliner");
        umkmProfile.setBusinessScale(BusinessScale.MIKRO);
        umkmProfile.setActive(true);

        freelancerProfile = new FreelancerProfile(freelancerUser, "Budi Freelancer");
        freelancerProfile.setId(200L);

        otherFreelancerProfile = new FreelancerProfile(otherFreelancerUser, "Sari Freelancer");
        otherFreelancerProfile.setId(201L);

        openRequest = new ServiceRequest(
                umkmProfile,
                "Foto Produk Kue",
                "Fotografi",
                "Butuh foto 10 varian kue",
                new BigDecimal("350000"),
                LocalDate.now().plusDays(5)
        );
        openRequest.setId(100L);
        openRequest.setStatus(RequestStatus.OPEN);
        openRequest.setActive(true);

        closedRequest = new ServiceRequest(
                umkmProfile,
                "Banner Promo",
                "Desain Grafis",
                "Banner promo lebaran",
                new BigDecimal("200000"),
                LocalDate.now().plusDays(5)
        );
        closedRequest.setId(101L);
        closedRequest.setStatus(RequestStatus.CLOSED);
        closedRequest.setActive(true);

        unansweredQuestion = new ClarificationQuestion(openRequest, freelancerProfile, "Apakah file mentah RAW juga dibutuhkan?");
        unansweredQuestion.setId(300L);

        answeredQuestion = new ClarificationQuestion(openRequest, freelancerProfile, "Apakah sesi foto di lokasi UMKM?");
        answeredQuestion.setId(301L);
        answeredQuestion.setAnswer("Ya, di dapur produksi kami.");
        answeredQuestion.setAnsweredAt(LocalDateTime.now());
    }

    @Test
    void getQuestionsByRequestId_Success() {
        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(clarificationQuestionRepository.findByRequestIdOrderByCreatedAtAsc(100L))
                .thenReturn(List.of(unansweredQuestion, answeredQuestion));

        List<ClarificationQuestionResponse> result = clarificationQuestionService.getQuestionsByRequestId(100L);

        assertEquals(2, result.size());
        assertEquals(300L, result.get(0).getId());
        assertFalse(result.get(0).isAnswered());
        assertEquals(301L, result.get(1).getId());
        assertTrue(result.get(1).isAnswered());
        assertEquals("Ya, di dapur produksi kami.", result.get(1).getAnswer());
    }

    @Test
    void askQuestion_Success() {
        CreateClarificationQuestionDto dto = new CreateClarificationQuestionDto("  Apakah background foto bebas?  ");

        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(freelancerProfileService.getOrCreateProfileEntity(20L)).thenReturn(freelancerProfile);
        when(clarificationQuestionRepository.save(any(ClarificationQuestion.class))).thenAnswer(invocation -> {
            ClarificationQuestion q = invocation.getArgument(0);
            q.setId(302L);
            return q;
        });

        ClarificationQuestionResponse response = clarificationQuestionService.askQuestion(20L, 100L, dto);

        assertNotNull(response);
        assertEquals(302L, response.getId());
        assertEquals(100L, response.getRequestId());
        assertEquals("Budi Freelancer", response.getFreelancerName());
        assertEquals("Apakah background foto bebas?", response.getQuestion());
        assertFalse(response.isAnswered());
    }

    @Test
    void askQuestion_Fails_WhenRequestNotOpen() {
        CreateClarificationQuestionDto dto = new CreateClarificationQuestionDto("Apakah masih bisa dilamar?");

        when(requestService.getActiveRequestEntityById(101L)).thenReturn(closedRequest);

        AppException ex = assertThrows(AppException.class,
                () -> clarificationQuestionService.askQuestion(20L, 101L, dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(clarificationQuestionRepository, never()).save(any());
    }

    @Test
    void askQuestion_Fails_WhenUserNotFreelancer() {
        CreateClarificationQuestionDto dto = new CreateClarificationQuestionDto("Pertanyaan dari UMKM?");
        FreelancerProfile nonFreelancerProfile = new FreelancerProfile(umkmOwnerUser, "UMKM User");

        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(freelancerProfileService.getOrCreateProfileEntity(10L)).thenReturn(nonFreelancerProfile);

        AppException ex = assertThrows(AppException.class,
                () -> clarificationQuestionService.askQuestion(10L, 100L, dto));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(clarificationQuestionRepository, never()).save(any());
    }

    @Test
    void updateQuestion_Success_BeforeAnswered() {
        UpdateClarificationQuestionDto dto = new UpdateClarificationQuestionDto("  Apakah perlu format PNG transparan?  ");

        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(clarificationQuestionRepository.findByIdAndRequestId(300L, 100L))
                .thenReturn(Optional.of(unansweredQuestion));
        when(clarificationQuestionRepository.save(any(ClarificationQuestion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ClarificationQuestionResponse response = clarificationQuestionService.updateQuestion(20L, 100L, 300L, dto);

        assertEquals("Apakah perlu format PNG transparan?", response.getQuestion());
        assertFalse(response.isAnswered());
    }

    @Test
    void updateQuestion_Fails_WhenAlreadyAnswered() {
        UpdateClarificationQuestionDto dto = new UpdateClarificationQuestionDto("Edit pertanyaan");

        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(clarificationQuestionRepository.findByIdAndRequestId(301L, 100L))
                .thenReturn(Optional.of(answeredQuestion));

        AppException ex = assertThrows(AppException.class,
                () -> clarificationQuestionService.updateQuestion(20L, 100L, 301L, dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(clarificationQuestionRepository, never()).save(any());
    }

    @Test
    void updateQuestion_Fails_WhenNotOwner() {
        UpdateClarificationQuestionDto dto = new UpdateClarificationQuestionDto("Edit pertanyaan orang lain");

        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(clarificationQuestionRepository.findByIdAndRequestId(300L, 100L))
                .thenReturn(Optional.of(unansweredQuestion));

        AppException ex = assertThrows(AppException.class,
                () -> clarificationQuestionService.updateQuestion(21L, 100L, 300L, dto));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(clarificationQuestionRepository, never()).save(any());
    }

    @Test
    void deleteQuestion_Success_BeforeAnswered() {
        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(clarificationQuestionRepository.findByIdAndRequestId(300L, 100L))
                .thenReturn(Optional.of(unansweredQuestion));

        clarificationQuestionService.deleteQuestion(20L, 100L, 300L);

        verify(clarificationQuestionRepository).delete(unansweredQuestion);
    }

    @Test
    void deleteQuestion_Fails_WhenAlreadyAnswered() {
        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(clarificationQuestionRepository.findByIdAndRequestId(301L, 100L))
                .thenReturn(Optional.of(answeredQuestion));

        AppException ex = assertThrows(AppException.class,
                () -> clarificationQuestionService.deleteQuestion(20L, 100L, 301L));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(clarificationQuestionRepository, never()).delete(any());
    }

    @Test
    void deleteQuestion_Fails_WhenNotOwner() {
        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(clarificationQuestionRepository.findByIdAndRequestId(300L, 100L))
                .thenReturn(Optional.of(unansweredQuestion));

        AppException ex = assertThrows(AppException.class,
                () -> clarificationQuestionService.deleteQuestion(21L, 100L, 300L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(clarificationQuestionRepository, never()).delete(any());
    }

    @Test
    void answerQuestion_Success_ByUmkmOwner() {
        AnswerClarificationQuestionDto dto = new AnswerClarificationQuestionDto("  Cukup JPEG resolusi tinggi saja.  ");

        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(clarificationQuestionRepository.findByIdAndRequestId(300L, 100L))
                .thenReturn(Optional.of(unansweredQuestion));
        when(clarificationQuestionRepository.save(any(ClarificationQuestion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ClarificationQuestionResponse response = clarificationQuestionService.answerQuestion(10L, 100L, 300L, dto);

        assertTrue(response.isAnswered());
        assertEquals("Cukup JPEG resolusi tinggi saja.", response.getAnswer());
        assertNotNull(response.getAnsweredAt());
    }

    @Test
    void answerQuestion_Fails_WhenNotUmkmOwner() {
        AnswerClarificationQuestionDto dto = new AnswerClarificationQuestionDto("Jawaban tidak sah");

        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);

        AppException ex = assertThrows(AppException.class,
                () -> clarificationQuestionService.answerQuestion(11L, 100L, 300L, dto));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(clarificationQuestionRepository, never()).save(any());
    }

    @Test
    void answerQuestion_Fails_WhenFreelancerTriesToAnswer() {
        AnswerClarificationQuestionDto dto = new AnswerClarificationQuestionDto("Freelancer mencoba jawab");

        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);

        AppException ex = assertThrows(AppException.class,
                () -> clarificationQuestionService.answerQuestion(20L, 100L, 300L, dto));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(clarificationQuestionRepository, never()).save(any());
    }

    @Test
    void answerQuestion_Fails_WhenRequestNotOpen() {
        AnswerClarificationQuestionDto dto = new AnswerClarificationQuestionDto("Jawaban terlambat");

        when(requestService.getActiveRequestEntityById(101L)).thenReturn(closedRequest);

        AppException ex = assertThrows(AppException.class,
                () -> clarificationQuestionService.answerQuestion(10L, 101L, 300L, dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(clarificationQuestionRepository, never()).save(any());
    }

    @Test
    void answerQuestion_Fails_WhenQuestionNotFound() {
        AnswerClarificationQuestionDto dto = new AnswerClarificationQuestionDto("Jawaban");

        when(requestService.getActiveRequestEntityById(100L)).thenReturn(openRequest);
        when(clarificationQuestionRepository.findByIdAndRequestId(999L, 100L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> clarificationQuestionService.answerQuestion(10L, 100L, 999L, dto));
    }
}
