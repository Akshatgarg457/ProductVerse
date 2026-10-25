package com.custommarket.backend.controller;

import com.custommarket.backend.dto.PaymentRequest;
import com.custommarket.backend.dto.PaymentResponse;
import com.custommarket.backend.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/api/payments/initiate/{orderId}")
    public ResponseEntity<PaymentResponse> initiatePayment(@PathVariable Long orderId,
                                                           @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.initiatePayment(orderId, request));
    }

    @PostMapping("/api/payments/{paymentId}/verify")
    public PaymentResponse verifyPayment(@PathVariable Long paymentId) {
        return paymentService.verifyPayment(paymentId);
    }

    @GetMapping("/api/payments/{paymentId}")
    public PaymentResponse getPayment(@PathVariable Long paymentId) {
        return paymentService.getPayment(paymentId);
    }

    @GetMapping("/api/payments/order/{orderId}")
    public PaymentResponse getPaymentByOrder(@PathVariable Long orderId) {
        return paymentService.getPaymentByOrder(orderId);
    }

    @GetMapping("/api/payments/history")
    public List<PaymentResponse> getPaymentHistory() {
        return paymentService.getPaymentHistory();
    }
}
