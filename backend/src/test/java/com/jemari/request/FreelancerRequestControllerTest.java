package com.jemari.request;

import com.jemari.common.exception.GlobalExceptionHandler;
import com.jemari.request.controller.FreelancerRequestController;
import com.jemari.request.dto.RequestReferencePhotoResponse;
import com.jemari.request.dto.RequestResponse;
import com.jemari.request.dto.UmkmSummaryResponse;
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

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class FreelancerRequestControllerTest {

    private MockMvc mockMvc;

    @Mock
    private RequestService requestService;

    @InjectMocks
    private FreelancerRequestController freelancerRequestController;

    private UserPrincipal freelancerPrincipal;
    private RequestResponse sampleDetail;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(20L);
        user.setEmail("freelancer@jemari.com");
        user.setRole(Role.FREELANCER);
        user.setActive(true);
        freelancerPrincipal = new UserPrincipal(user);

        UmkmSummaryResponse umkm = new UmkmSummaryResponse();
        umkm.setId(10L);
        umkm.setBusinessName("Toko Kue Ani");
        umkm.setCategory("Kuliner");
        umkm.setBusinessScale("MIKRO");
        umkm.setBusinessScaleLabel("Usaha Mikro");
        umkm.setLogoUrl("/uploads/ani-logo.png");

        sampleDetail = new RequestResponse();
        sampleDetail.setId(100L);
        sampleDetail.setTitle("Foto Produk Kue");
        sampleDetail.setCategory("Fotografi");
        sampleDetail.setDescription("Foto 10 varian kue");
        sampleDetail.setBudget(new BigDecimal("350000"));
        sampleDetail.setDeadline(LocalDate.now().plusDays(5));
        sampleDetail.setStatus(RequestStatus.OPEN);
        sampleDetail.setStatusLabel("Dibuka");
        sampleDetail.setAvailable(true);
        sampleDetail.setUmkm(umkm);
        sampleDetail.setReferencePhotos(List.of(
                new RequestReferencePhotoResponse(1L, "/api/requests/100/reference-photos/file/100/sample.jpg", "sample.jpg", 1)
        ));
        sampleDetail.setSaved(true);
        sampleDetail.setSavedRequestId(500L);
        sampleDetail.setSavedNote("Catatan saya");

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

        mockMvc = MockMvcBuilders.standaloneSetup(freelancerRequestController)
                .setCustomArgumentResolvers(principalResolver)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getOpenRequests_WithFilters_Success() throws Exception {
        when(requestService.searchOpenRequests(
                eq("kue"),
                eq("Fotografi"),
                eq(new BigDecimal("100000")),
                eq(new BigDecimal("500000")),
                eq("deadline"),
                eq(20L)
        )).thenReturn(List.of(sampleDetail));

        mockMvc.perform(get("/api/freelancer/requests")
                        .param("keyword", "kue")
                        .param("category", "Fotografi")
                        .param("budgetMin", "100000")
                        .param("budgetMax", "500000")
                        .param("sort", "deadline"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(100))
                .andExpect(jsonPath("$.data[0].saved").value(true))
                .andExpect(jsonPath("$.data[0].umkm.businessName").value("Toko Kue Ani"));
    }

    @Test
    void getOpenRequestDetail_Available_Success() throws Exception {
        when(requestService.getRequestDetailForFreelancer(100L, 20L))
                .thenReturn(sampleDetail);

        mockMvc.perform(get("/api/freelancer/requests/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.available").value(true))
                .andExpect(jsonPath("$.data.referencePhotos[0].originalName").value("sample.jpg"))
                .andExpect(jsonPath("$.data.savedRequestId").value(500));
    }

    @Test
    void getOpenRequestDetail_Closed_ReturnsUnavailableNotice() throws Exception {
        sampleDetail.setStatus(RequestStatus.CLOSED);
        sampleDetail.setStatusLabel("Ditutup");
        sampleDetail.setAvailable(false);
        sampleDetail.setAvailabilityMessage("Request tidak lagi tersedia");

        when(requestService.getRequestDetailForFreelancer(100L, 20L))
                .thenReturn(sampleDetail);

        mockMvc.perform(get("/api/freelancer/requests/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.available").value(false))
                .andExpect(jsonPath("$.data.availabilityMessage").value("Request tidak lagi tersedia"));
    }
}
