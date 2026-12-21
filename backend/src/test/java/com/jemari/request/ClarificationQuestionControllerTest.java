package com.jemari.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.GlobalExceptionHandler;
import com.jemari.request.controller.ClarificationQuestionController;
import com.jemari.request.dto.AnswerClarificationQuestionDto;
import com.jemari.request.dto.ClarificationQuestionResponse;
import com.jemari.request.dto.CreateClarificationQuestionDto;
import com.jemari.request.dto.UpdateClarificationQuestionDto;
import com.jemari.request.service.ClarificationQuestionService;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ClarificationQuestionControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ClarificationQuestionService clarificationQuestionService;

    @InjectMocks
    private ClarificationQuestionController clarificationQuestionController;

    private ObjectMapper objectMapper;
    private UserPrincipal activePrincipal;
    private UserPrincipal freelancerPrincipal;
    private UserPrincipal umkmPrincipal;
    private ClarificationQuestionResponse sampleResponse;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        User freelancerUser = new User();
        freelancerUser.setId(20L);
        freelancerUser.setEmail("freelancer@jemari.com");
        freelancerUser.setRole(Role.FREELANCER);
        freelancerUser.setActive(true);
        freelancerPrincipal = new UserPrincipal(freelancerUser);

        User umkmUser = new User();
        umkmUser.setId(10L);
        umkmUser.setEmail("umkm@jemari.com");
        umkmUser.setRole(Role.UMKM);
        umkmUser.setActive(true);
        umkmPrincipal = new UserPrincipal(umkmUser);

        activePrincipal = freelancerPrincipal;

        sampleResponse = new ClarificationQuestionResponse();
        sampleResponse.setId(300L);
        sampleResponse.setRequestId(100L);
        sampleResponse.setFreelancerProfileId(200L);
        sampleResponse.setFreelancerUserId(20L);
        sampleResponse.setFreelancerName("Budi Freelancer");
        sampleResponse.setQuestion("Apakah file mentah RAW dibutuhkan?");
        sampleResponse.setAnswered(false);

        HandlerMethodArgumentResolver principalResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class)
                        && parameter.getParameterType().equals(UserPrincipal.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter,
                                          ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest,
                                          WebDataBinderFactory binderFactory) {
                return activePrincipal;
            }
        };

        mockMvc = MockMvcBuilders.standaloneSetup(clarificationQuestionController)
                .setCustomArgumentResolvers(principalResolver)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getQuestions_Success() throws Exception {
        when(clarificationQuestionService.getQuestionsByRequestId(100L))
                .thenReturn(List.of(sampleResponse));

        mockMvc.perform(get("/api/requests/100/questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(300))
                .andExpect(jsonPath("$.data[0].question").value("Apakah file mentah RAW dibutuhkan?"));
    }

    @Test
    void askQuestion_Success() throws Exception {
        activePrincipal = freelancerPrincipal;
        CreateClarificationQuestionDto dto = new CreateClarificationQuestionDto("Apakah file mentah RAW dibutuhkan?");

        when(clarificationQuestionService.askQuestion(eq(20L), eq(100L), any(CreateClarificationQuestionDto.class)))
                .thenReturn(sampleResponse);

        mockMvc.perform(post("/api/requests/100/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(300))
                .andExpect(jsonPath("$.data.freelancerName").value("Budi Freelancer"));
    }

    @Test
    void askQuestion_ValidationError_WhenBlank() throws Exception {
        activePrincipal = freelancerPrincipal;
        CreateClarificationQuestionDto dto = new CreateClarificationQuestionDto("   ");

        mockMvc.perform(post("/api/requests/100/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void updateQuestion_Success() throws Exception {
        activePrincipal = freelancerPrincipal;
        UpdateClarificationQuestionDto dto = new UpdateClarificationQuestionDto("Pertanyaan diperbarui?");

        ClarificationQuestionResponse updated = new ClarificationQuestionResponse();
        updated.setId(300L);
        updated.setRequestId(100L);
        updated.setQuestion("Pertanyaan diperbarui?");
        updated.setAnswered(false);

        when(clarificationQuestionService.updateQuestion(eq(20L), eq(100L), eq(300L), any(UpdateClarificationQuestionDto.class)))
                .thenReturn(updated);

        mockMvc.perform(put("/api/requests/100/questions/300")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.question").value("Pertanyaan diperbarui?"));
    }

    @Test
    void deleteQuestion_Success() throws Exception {
        activePrincipal = freelancerPrincipal;
        doNothing().when(clarificationQuestionService).deleteQuestion(20L, 100L, 300L);

        mockMvc.perform(delete("/api/requests/100/questions/300"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void answerQuestion_Success() throws Exception {
        activePrincipal = umkmPrincipal;
        AnswerClarificationQuestionDto dto = new AnswerClarificationQuestionDto("Ya, butuh file RAW juga.");

        ClarificationQuestionResponse answered = new ClarificationQuestionResponse();
        answered.setId(300L);
        answered.setRequestId(100L);
        answered.setQuestion("Apakah file mentah RAW dibutuhkan?");
        answered.setAnswer("Ya, butuh file RAW juga.");
        answered.setAnswered(true);

        when(clarificationQuestionService.answerQuestion(eq(10L), eq(100L), eq(300L), any(AnswerClarificationQuestionDto.class)))
                .thenReturn(answered);

        mockMvc.perform(patch("/api/requests/100/questions/300/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.answered").value(true))
                .andExpect(jsonPath("$.data.answer").value("Ya, butuh file RAW juga."));
    }

    @Test
    void answerQuestion_Forbidden_WhenNotOwner() throws Exception {
        activePrincipal = umkmPrincipal;
        AnswerClarificationQuestionDto dto = new AnswerClarificationQuestionDto("Coba jawab");

        when(clarificationQuestionService.answerQuestion(eq(10L), eq(100L), eq(300L), any(AnswerClarificationQuestionDto.class)))
                .thenThrow(new AppException("Hanya UMKM pemilik request yang dapat menjawab pertanyaan pada request ini", HttpStatus.FORBIDDEN));

        mockMvc.perform(patch("/api/requests/100/questions/300/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }
}
