package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.PaymentResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.model.PaymentMethod;
import com.custommarket.backend.model.PaymentStatus;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PaymentController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    private PaymentResponse paymentResponse(PaymentStatus status) {
        return new PaymentResponse(
                500L, 900L, "MOCK-PAY-abc", new BigDecimal("119.97"),
                PaymentMethod.UPI, status, null, null);
    }

    @Test
    void initiateWithoutAuthReturns401() throws Exception {
        mockMvc.perform(post("/api/payments/initiate/900")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void initiateReturnsCreatedPayment() throws Exception {
        when(paymentService.initiatePayment(eq(900L), any())).thenReturn(paymentResponse(PaymentStatus.PENDING));

        mockMvc.perform(post("/api/payments/initiate/900")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(500))
                .andExpect(jsonPath("$.orderId").value(900))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.amount").value(119.97))
                .andExpect(jsonPath("$.paymentMethod").value("UPI"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void initiateRejectsMissingPaymentMethod() throws Exception {
        mockMvc.perform(post("/api/payments/initiate/900")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.paymentMethod").exists());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void initiateRejectsUnknownPaymentMethod() throws Exception {
        mockMvc.perform(post("/api/payments/initiate/900")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"BITCOIN\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void initiateRejectsAlreadyPaidOrder() throws Exception {
        when(paymentService.initiatePayment(eq(900L), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order has already been paid"));

        mockMvc.perform(post("/api/payments/initiate/900")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Order has already been paid"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void initiateRejectsDuplicatePendingPayment() throws Exception {
        when(paymentService.initiatePayment(eq(900L), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "A pending payment already exists for this order"));

        mockMvc.perform(post("/api/payments/initiate/900")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A pending payment already exists for this order"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void verifyReturnsPaidPayment() throws Exception {
        when(paymentService.verifyPayment(500L)).thenReturn(paymentResponse(PaymentStatus.PAID));

        mockMvc.perform(post("/api/payments/500/verify"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(500))
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void verifyRejectsAnotherUsersPayment() throws Exception {
        when(paymentService.verifyPayment(500L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        mockMvc.perform(post("/api/payments/500/verify"))
                .andExpect(status().isNotFound());
    }

    @Test
    void verifyWithoutAuthReturns401() throws Exception {
        mockMvc.perform(post("/api/payments/500/verify"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getPaymentReturnsDetails() throws Exception {
        when(paymentService.getPayment(500L)).thenReturn(paymentResponse(PaymentStatus.PENDING));

        mockMvc.perform(get("/api/payments/500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value("MOCK-PAY-abc"))
                .andExpect(jsonPath("$.orderId").value(900));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getPaymentRejectsAnotherUsersPayment() throws Exception {
        when(paymentService.getPayment(500L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        mockMvc.perform(get("/api/payments/500"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Payment not found"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getPaymentByOrderReturnsPayment() throws Exception {
        when(paymentService.getPaymentByOrder(900L)).thenReturn(paymentResponse(PaymentStatus.PENDING));

        mockMvc.perform(get("/api/payments/order/900"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(900));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void historyReturnsOwnPayments() throws Exception {
        when(paymentService.getPaymentHistory())
                .thenReturn(List.of(paymentResponse(PaymentStatus.PAID), paymentResponse(PaymentStatus.FAILED)));

        mockMvc.perform(get("/api/payments/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void historyWithoutAuthReturns401() throws Exception {
        mockMvc.perform(get("/api/payments/history"))
                .andExpect(status().isUnauthorized());
    }
}
