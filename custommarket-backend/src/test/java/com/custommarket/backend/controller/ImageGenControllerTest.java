package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.GenerateImageRequest;
import com.custommarket.backend.dto.GenerateImageResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.ImageGenService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ImageGenController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class ImageGenControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ImageGenService imageGenService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void generateWithoutAuthReturns401() throws Exception {
        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"a red coffee mug\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void generateAllowedForAuthenticatedAdmin() throws Exception {
        when(imageGenService.generate(any(GenerateImageRequest.class)))
                .thenReturn(new GenerateImageResponse("https://img.example.com/mug", true));

        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"a red coffee mug\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value("https://img.example.com/mug"))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void generateAllowedForAnyAuthenticatedUser() throws Exception {
        when(imageGenService.generate(any(GenerateImageRequest.class)))
                .thenReturn(new GenerateImageResponse("https://img.example.com/mountain", true));

        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"mountain scene\", \"width\": 512, \"height\": 512}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value("https://img.example.com/mountain"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void structuredDesignFieldsAreForwarded() throws Exception {
        when(imageGenService.generate(any(GenerateImageRequest.class)))
                .thenReturn(new GenerateImageResponse("https://img.example.com/hero", true));

        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prompt": "a Goku-inspired anime hero",
                                  "width": 768,
                                  "height": 768,
                                  "style": "anime",
                                  "productName": "Oversized tee",
                                  "placement": "front",
                                  "composition": "centered",
                                  "background": "transparent"
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<GenerateImageRequest> captor = ArgumentCaptor.forClass(GenerateImageRequest.class);
        verify(imageGenService).generate(captor.capture());
        GenerateImageRequest request = captor.getValue();
        assertThat(request.getPrompt()).isEqualTo("a Goku-inspired anime hero");
        assertThat(request.getStyle()).isEqualTo("anime");
        assertThat(request.getProductName()).isEqualTo("Oversized tee");
        assertThat(request.getPlacement()).isEqualTo("front");
        assertThat(request.getComposition()).isEqualTo("centered");
        assertThat(request.getBackground()).isEqualTo("transparent");
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void emptyPromptRejected() throws Exception {
        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.prompt").value("Prompt is required"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void promptExceedingMaximumLengthRejected() throws Exception {
        String tooLong = "a".repeat(501);

        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.prompt").value("Prompt cannot exceed 500 characters"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void widthBelowMinimumRejected() throws Exception {
        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"mug\", \"width\": 32}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.width").value("Width must be at least 64 pixels"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void widthAboveMaximumRejected() throws Exception {
        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"mug\", \"width\": 2048}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.width").value("Width cannot exceed 1024 pixels"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void heightBelowMinimumRejected() throws Exception {
        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"mug\", \"height\": 16}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.height").value("Height must be at least 64 pixels"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void styleExceedingMaximumLengthRejected() throws Exception {
        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"mug\", \"style\": \"" + "x".repeat(41) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.style").value("Style cannot exceed 40 characters"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void missingRequestBodyRejected() throws Exception {
        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or missing request body"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void malformedJsonBodyRejected() throws Exception {
        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or missing request body"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void unavailableProviderReturnsControlledResponse() throws Exception {
        when(imageGenService.generate(any(GenerateImageRequest.class)))
                .thenReturn(new GenerateImageResponse(null, false));

        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"mug\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.imageUrl").doesNotExist());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void rateLimitResponseExposesRetryTimingWithoutProviderDetails() throws Exception {
        GenerateImageResponse response = GenerateImageResponse.failure(
                com.custommarket.backend.ai.ImageGenFailureReason.RATE_LIMITED, 45);
        when(imageGenService.generate(any(GenerateImageRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"mug\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.reason").value("rate_limited"))
                .andExpect(jsonPath("$.retryAfterSeconds").value(45));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void responseExposesNoConfigurationDetails() throws Exception {
        when(imageGenService.generate(any(GenerateImageRequest.class)))
                .thenReturn(new GenerateImageResponse("https://img.example.com/mug", true));

        mockMvc.perform(post("/api/ai-image/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\": \"mug\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apiKey").doesNotExist())
                .andExpect(jsonPath("$.apiUrl").doesNotExist())
                .andExpect(jsonPath("$.model").doesNotExist());
    }
}
