package com.jemari.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.GlobalExceptionHandler;
import com.jemari.request.controller.SavedRequestController;
import com.jemari.request.dto.SaveRequestDto;
import com.jemari.request.dto.SavedRequestResponse;
import com.jemari.request.dto.UpdateSavedRequestNoteDto;
import com.jemari.request.service.SavedRequestService;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SavedRequestControllerTest {

    private MockMvc mockMvc;

    @Mock
    private SavedRequestService savedRequestService;

    @InjectMocks
    private SavedRequestController savedRequestController;

    private ObjectMapper objectMapper;
    private UserPrincipal freelancerPrincipal;
    private SavedRequestResponse sampleResponse;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        User user = new User();
        user.setId(20L);
        user.setEmail("freelancer@jemari.com");
        user.setRole(Role.FREELANCER);
        user.setActive(true);
        freelancerPrincipal = new UserPrincipal(user);

        sampleResponse = new SavedRequestResponse();
        sampleResponse.setId(500L);
        sampleResponse.setRequestId(100L);
        sampleResponse.setRequestTitle("Foto Produk Kue");
        sampleResponse.setRequestCategory("Fotografi");
        sampleResponse.setBudget(new BigDecimal("350000"));
        sampleResponse.setDeadline(LocalDate.now().plusDays(5));
        sampleResponse.setRequestStatus(RequestStatus.OPEN);
        sampleResponse.setRequestStatusLabel("Dibuka");
        sampleResponse.setAvailable(true);
        sampleResponse.setUmkmBusinessName("Toko Kue Ani");
        sampleResponse.setNote("Cocok dengan portofolio saya");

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
                return freelancerPrincipal;
            }
        };

        mockMvc = MockMvcBuilders.standaloneSetup(savedRequestController)
                .setCustomArgumentResolvers(principalResolver)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void saveRequest_Success() throws Exception {
        SaveRequestDto dto = new SaveRequestDto(100L, "Cocok dengan portofolio saya");

        when(savedRequestService.saveRequest(eq(20L), any(SaveRequestDto.class)))
                .thenReturn(sampleResponse);

        mockMvc.perform(post("/api/freelancer/saved-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(500))
                .andExpect(jsonPath("$.data.requestId").value(100))
                .andExpect(jsonPath("$.data.note").value("Cocok dengan portofolio saya"));
    }

    @Test
    void saveRequest_Fail_ValidationMissingRequestId() throws Exception {
        SaveRequestDto dto = new SaveRequestDto(null, "Tanpa ID");

        mockMvc.perform(post("/api/freelancer/saved-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void saveRequest_Fail_DuplicateConflict() throws Exception {
        SaveRequestDto dto = new SaveRequestDto(100L, "Catatan");

        when(savedRequestService.saveRequest(eq(20L), any(SaveRequestDto.class)))
                .thenThrow(new AppException("Request ini sudah ada di daftar tersimpan Anda", HttpStatus.CONFLICT));

        mockMvc.perform(post("/api/freelancer/saved-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getMySavedRequests_Success() throws Exception {
        when(savedRequestService.getMySavedRequests(20L))
                .thenReturn(List.of(sampleResponse));

        mockMvc.perform(get("/api/freelancer/saved-requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(500))
                .andExpect(jsonPath("$.data[0].requestTitle").value("Foto Produk Kue"));
    }

    @Test
    void updateNote_PutAndPatch_Success() throws Exception {
        sampleResponse.setNote("Catatan baru");
        UpdateSavedRequestNoteDto dto = new UpdateSavedRequestNoteDto("Catatan baru");

        when(savedRequestService.updateNote(eq(20L), eq(500L), any(UpdateSavedRequestNoteDto.class)))
                .thenReturn(sampleResponse);

        mockMvc.perform(put("/api/freelancer/saved-requests/500")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.note").value("Catatan baru"));

        mockMvc.perform(patch("/api/freelancer/saved-requests/500")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.note").value("Catatan baru"));
    }

    @Test
    void deleteSavedRequest_Success() throws Exception {
        doNothing().when(savedRequestService).deleteSavedRequest(20L, 500L);

        mockMvc.perform(delete("/api/freelancer/saved-requests/500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
