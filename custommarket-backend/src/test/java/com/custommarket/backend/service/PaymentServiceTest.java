package com.custommarket.backend.service;

import com.custommarket.backend.dto.PaymentRequest;
import com.custommarket.backend.dto.PaymentResponse;
import com.custommarket.backend.gateway.PaymentGateway;
import com.custommarket.backend.model.Order;
import com.custommarket.backend.model.OrderStatus;
import com.custommarket.backend.model.Payment;
import com.custommarket.backend.model.PaymentMethod;
import com.custommarket.backend.model.PaymentStatus;
import com.custommarket.backend.model.Role;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.OrderRepository;
import com.custommarket.backend.repository.PaymentRepository;
import com.custommarket.backend.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PaymentGateway paymentGateway;
    @Mock
    private InventoryReservationService reservationService;

    @InjectMocks
    private PaymentService paymentService;

    private User user;
    private Order order;
    private Payment pendingPayment;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(7L);
        user.setUsername("john");
        user.setRole(Role.USER);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("john", null, List.of()));
        lenient().when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        order = order(900L, OrderStatus.PENDING, PaymentStatus.PENDING);
        pendingPayment = payment(500L, PaymentStatus.PENDING, "MOCK-PAY-abc");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private Order order(Long id, OrderStatus status, PaymentStatus paymentStatus) {
        Order order = new Order();
        order.setId(id);
        order.setUser(user);
        order.setStatus(status);
        order.setPaymentStatus(paymentStatus);
        order.setTotalAmount(new BigDecimal("119.97"));
        order.setShippingAddress("221B Baker Street");
        return order;
    }

    private Payment payment(Long id, PaymentStatus status, String transactionId) {
        Payment payment = new Payment();
        payment.setId(id);
        payment.setOrder(order);
        payment.setTransactionId(transactionId);
        payment.setAmount(order.getTotalAmount());
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setStatus(status);
        return payment;
    }

    private PaymentRequest request() {
        return new PaymentRequest(PaymentMethod.UPI);
    }

    private void stubSuccessfulInitiation() {
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(900L)).thenReturn(Optional.empty());
        when(paymentGateway.createPaymentSession(any(Order.class), any(PaymentMethod.class)))
                .thenReturn(new PaymentGateway.PaymentSession("MOCK-PAY-ref-1"));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    // --- Initiation ---

    @Test
    void initiateCreatesPendingPaymentWithServerSideAmount() {
        stubSuccessfulInitiation();

        PaymentResponse response = paymentService.initiatePayment(900L, request());

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        Payment saved = captor.getValue();
        assertEquals(order, saved.getOrder());
        assertEquals(0, saved.getAmount().compareTo(new BigDecimal("119.97")));
        assertEquals(PaymentStatus.PENDING, saved.getStatus());
        assertEquals(PaymentMethod.UPI, saved.getPaymentMethod());
        assertEquals("MOCK-PAY-ref-1", saved.getTransactionId());
        assertNull(saved.getPaidAt());
        assertEquals(PaymentStatus.PENDING, response.getStatus());
    }

    @Test
    void initiateRejectsMissingOrder() {
        when(orderRepository.findByIdAndUserId(999L, 7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.initiatePayment(999L, request()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Order not found", exception.getReason());
        verify(paymentGateway, never()).createPaymentSession(any(), any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void initiateRejectsAnotherUsersOrder() {
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.initiatePayment(900L, request()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(paymentGateway, never()).createPaymentSession(any(), any());
    }

    @Test
    void initiateRejectsShippedOrder() {
        order.setStatus(OrderStatus.SHIPPED);
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.initiatePayment(900L, request()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Order is not in a payable state", exception.getReason());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void initiateRejectsCancelledOrder() {
        order.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.initiatePayment(900L, request()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Order is not in a payable state", exception.getReason());
    }

    @Test
    void initiateRejectsAlreadyPaidOrder() {
        order.setPaymentStatus(PaymentStatus.PAID);
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.initiatePayment(900L, request()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Order has already been paid", exception.getReason());
        verify(paymentGateway, never()).createPaymentSession(any(), any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void initiateRejectsRefundedOrder() {
        order.setPaymentStatus(PaymentStatus.REFUNDED);
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.initiatePayment(900L, request()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void initiateRejectsDuplicatePendingPayment() {
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(900L)).thenReturn(Optional.of(pendingPayment));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.initiatePayment(900L, request()));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("A pending payment already exists for this order", exception.getReason());
        verify(paymentGateway, never()).createPaymentSession(any(), any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void initiateReusesFailedPaymentRecordForRetry() {
        Payment failed = payment(500L, PaymentStatus.FAILED, "MOCK-PAY-old");
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(900L)).thenReturn(Optional.of(failed));
        when(paymentGateway.createPaymentSession(any(Order.class), any(PaymentMethod.class)))
                .thenReturn(new PaymentGateway.PaymentSession("MOCK-PAY-ref-2"));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = paymentService.initiatePayment(900L, request());

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        Payment saved = captor.getValue();
        assertEquals(500L, saved.getId());
        assertEquals(PaymentStatus.PENDING, saved.getStatus());
        assertEquals("MOCK-PAY-ref-2", saved.getTransactionId());
        assertNull(saved.getPaidAt());
        assertEquals(PaymentStatus.PENDING, response.getStatus());
    }

    @Test
    void initiateLeavesNoRecordWhenGatewayFails() {
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(900L)).thenReturn(Optional.empty());
        when(paymentGateway.createPaymentSession(any(Order.class), any(PaymentMethod.class)))
                .thenThrow(new RuntimeException("provider outage"));

        assertThrows(RuntimeException.class, () -> paymentService.initiatePayment(900L, request()));

        verify(paymentRepository, never()).save(any());
    }

    // --- Verification ---

    @Test
    void verifyMarksPaymentPaidAndUpdatesOrder() {
        when(paymentRepository.findById(500L)).thenReturn(Optional.of(pendingPayment));
        when(paymentGateway.verifyPayment("MOCK-PAY-abc"))
                .thenReturn(new PaymentGateway.PaymentResult(true, "MOCK-TXN-xyz"));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = paymentService.verifyPayment(500L);

        assertEquals(PaymentStatus.PAID, response.getStatus());
        assertEquals("MOCK-TXN-xyz", response.getTransactionId());
        assertNotNull(response.getPaidAt());
        assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void verifyMarksPaymentFailedWhenGatewayReportsFailure() {
        when(paymentRepository.findById(500L)).thenReturn(Optional.of(pendingPayment));
        when(paymentGateway.verifyPayment("MOCK-PAY-abc"))
                .thenReturn(new PaymentGateway.PaymentResult(false, null));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = paymentService.verifyPayment(500L);

        assertEquals(PaymentStatus.FAILED, response.getStatus());
        assertNull(response.getPaidAt());
        assertEquals(PaymentStatus.FAILED, order.getPaymentStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void verifyIsIdempotentForAlreadyPaidPayment() {
        Payment paid = payment(500L, PaymentStatus.PAID, "MOCK-TXN-xyz");
        paid.setPaidAt(java.time.LocalDateTime.now());
        when(paymentRepository.findById(500L)).thenReturn(Optional.of(paid));

        PaymentResponse response = paymentService.verifyPayment(500L);

        assertEquals(PaymentStatus.PAID, response.getStatus());
        verify(paymentGateway, never()).verifyPayment(any());
        verify(paymentRepository, never()).save(any());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void verifyRejectsFailedPayment() {
        Payment failed = payment(500L, PaymentStatus.FAILED, "MOCK-PAY-old");
        when(paymentRepository.findById(500L)).thenReturn(Optional.of(failed));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.verifyPayment(500L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("already failed"));
        verify(paymentGateway, never()).verifyPayment(any());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void verifyRejectsMissingPayment() {
        when(paymentRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.verifyPayment(999L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Payment not found", exception.getReason());
    }

    @Test
    void verifyRejectsAnotherUsersPayment() {
        User other = new User();
        other.setId(8L);
        other.setUsername("alice");
        order.setUser(other);
        when(paymentRepository.findById(500L)).thenReturn(Optional.of(pendingPayment));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.verifyPayment(500L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Payment not found", exception.getReason());
        verify(paymentGateway, never()).verifyPayment(any());
    }

    // --- Reads ---

    @Test
    void getPaymentReturnsOwnedPaymentDetails() {
        when(paymentRepository.findById(500L)).thenReturn(Optional.of(pendingPayment));

        PaymentResponse response = paymentService.getPayment(500L);

        assertEquals(500L, response.getId());
        assertEquals(900L, response.getOrderId());
        assertEquals(0, response.getAmount().compareTo(new BigDecimal("119.97")));
        assertEquals(PaymentMethod.UPI, response.getPaymentMethod());
        assertEquals(PaymentStatus.PENDING, response.getStatus());
    }

    @Test
    void getPaymentByOrderReturnsPayment() {
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(900L)).thenReturn(Optional.of(pendingPayment));

        PaymentResponse response = paymentService.getPaymentByOrder(900L);

        assertEquals(500L, response.getId());
        assertEquals("MOCK-PAY-abc", response.getTransactionId());
    }

    @Test
    void getPaymentByOrderRejectsMissingOrder() {
        when(orderRepository.findByIdAndUserId(999L, 7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.getPaymentByOrder(999L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Order not found", exception.getReason());
    }

    @Test
    void getPaymentByOrderRejectsOrderWithoutPayment() {
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(900L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.getPaymentByOrder(900L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Payment not found", exception.getReason());
    }

    @Test
    void getPaymentHistoryReturnsOnlyOwnPayments() {
        Order olderOrder = order(901L, OrderStatus.DELIVERED, PaymentStatus.PAID);
        Payment paid = payment(501L, PaymentStatus.PAID, "MOCK-TXN-2");
        paid.setOrder(olderOrder);
        when(paymentRepository.findByOrderUserId(7L)).thenReturn(List.of(pendingPayment, paid));

        List<PaymentResponse> history = paymentService.getPaymentHistory();

        assertEquals(2, history.size());
        assertEquals(500L, history.get(0).getId());
        assertEquals(501L, history.get(1).getId());
    }
}
