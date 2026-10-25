package com.custommarket.backend.service;

import com.custommarket.backend.dto.PaymentRequest;
import com.custommarket.backend.dto.PaymentResponse;
import com.custommarket.backend.gateway.PaymentGateway;
import com.custommarket.backend.model.Order;
import com.custommarket.backend.model.OrderStatus;
import com.custommarket.backend.model.Payment;
import com.custommarket.backend.model.PaymentStatus;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.OrderRepository;
import com.custommarket.backend.repository.PaymentRepository;
import com.custommarket.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import com.custommarket.backend.service.InventoryReservationService;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final Set<OrderStatus> PAYABLE_ORDER_STATUSES =
            Set.of(OrderStatus.PENDING, OrderStatus.CONFIRMED);

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PaymentGateway paymentGateway;
    private final InventoryReservationService reservationService;

    @Transactional
    public PaymentResponse initiatePayment(Long orderId, PaymentRequest request) {
        User user = getAuthenticatedUser();
        Order order = findOwnedOrder(orderId, user);

        if (!PAYABLE_ORDER_STATUSES.contains(order.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order is not in a payable state");
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order has already been paid");
        }
        if (order.getPaymentStatus() == PaymentStatus.REFUNDED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order is not eligible for payment");
        }

        Payment existing = paymentRepository.findByOrderId(order.getId()).orElse(null);
        if (existing != null) {
            if (existing.getStatus() == PaymentStatus.PENDING) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A pending payment already exists for this order");
            }
            if (existing.getStatus() == PaymentStatus.PAID || existing.getStatus() == PaymentStatus.REFUNDED) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order has already been paid");
            }
        }

        // Provider call happens before any persistence so a gateway failure leaves no record behind
        PaymentGateway.PaymentSession session = paymentGateway.createPaymentSession(order, request.getPaymentMethod());

        Payment payment;
        if (existing != null) {
            // One-to-one constraint allows only one payment per order: reset the failed record for retry
            payment = existing;
            payment.setPaidAt(null);
        } else {
            payment = new Payment();
            payment.setOrder(order);
            payment.setAmount(order.getTotalAmount());
        }
        payment.setStatus(PaymentStatus.PENDING);
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setTransactionId(session.providerReference());

        return toResponse(paymentRepository.save(payment));
    }

    @Transactional
    public PaymentResponse verifyPayment(Long paymentId) {
        User user = getAuthenticatedUser();
        Payment payment = findOwnedPayment(paymentId, user);

        if (payment.getStatus() == PaymentStatus.PAID) {
            // Idempotent: a repeated success callback must not re-process the payment
            return toResponse(payment);
        }
        if (payment.getStatus() == PaymentStatus.FAILED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment has already failed. Initiate a new payment");
        }

        PaymentGateway.PaymentResult result = paymentGateway.verifyPayment(payment.getTransactionId());
        Order order = payment.getOrder();

        if (result.successful()) {
            payment.setStatus(PaymentStatus.PAID);
            payment.setTransactionId(result.providerTransactionId());
            payment.setPaidAt(LocalDateTime.now());
            order.setPaymentStatus(PaymentStatus.PAID);
            reservationService.consumeReservations(order);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            order.setPaymentStatus(PaymentStatus.FAILED);
            reservationService.releaseReservations(order);
        }

        orderRepository.save(order);
        return toResponse(paymentRepository.save(payment));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long paymentId) {
        User user = getAuthenticatedUser();
        return toResponse(findOwnedPayment(paymentId, user));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrder(Long orderId) {
        User user = getAuthenticatedUser();
        Order order = findOwnedOrder(orderId, user);
        Payment payment = paymentRepository.findByOrderId(order.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentHistory() {
        User user = getAuthenticatedUser();
        return paymentRepository.findByOrderUserId(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private Order findOwnedOrder(Long orderId, User user) {
        return orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    private Payment findOwnedPayment(Long paymentId, User user) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        // Payments belonging to other users are treated as non-existent
        if (!payment.getOrder().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found");
        }
        return payment;
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrder() != null ? payment.getOrder().getId() : null,
                payment.getTransactionId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getPaidAt(),
                payment.getCreatedAt()
        );
    }
}
