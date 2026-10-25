package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.ChatbotMessageResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.ChatbotService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ChatbotController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class ChatbotControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatbotService chatbotService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void messageWithoutAuthReturns401() throws Exception {
        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"How do I vote?\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void messageAllowedForAuthenticatedUser() throws Exception {
        when(chatbotService.handleMessage("How do I vote for a product?"))
                .thenReturn(new ChatbotMessageResponse("Open the Marketplace page and click Vote.", true));

        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"How do I vote for a product?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Open the Marketplace page and click Vote."))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void emptyMessageRejected() throws Exception {
        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Message must not be empty"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void whitespaceOnlyMessageRejected() throws Exception {
        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Message must not be empty"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void messageExceedingMaximumLengthRejected() throws Exception {
        String tooLong = "a".repeat(1001);

        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Message must not exceed 1000 characters"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void missingRequestBodyRejected() throws Exception {
        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or missing request body"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void malformedJsonBodyRejected() throws Exception {
        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or missing request body"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void unavailableAssistantReturnsControlledResponse() throws Exception {
        when(chatbotService.handleMessage("How do I refund my order?"))
                .thenReturn(new ChatbotMessageResponse(
                        "The AI support assistant is temporarily unavailable. Please try again in a few minutes.",
                        false));

        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"How do I refund my order?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.reply").value(
                        "The AI support assistant is temporarily unavailable. Please try again in a few minutes."));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void responseExposesNoConfigurationDetails() throws Exception {
        when(chatbotService.handleMessage("How do I checkout?"))
                .thenReturn(new ChatbotMessageResponse("Add items to your cart and click Checkout.", true));

        mockMvc.perform(post("/api/chatbot/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"How do I checkout?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Add items to your cart and click Checkout."))
                .andExpect(jsonPath("$.apiKey").doesNotExist())
                .andExpect(jsonPath("$.apiUrl").doesNotExist())
                .andExpect(jsonPath("$.model").doesNotExist());
    }
}
