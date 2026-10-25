package com.custommarket.backend.service;

import com.custommarket.backend.dto.AdminDashboardResponse;
import com.custommarket.backend.dto.OrderItemResponse;
import com.custommarket.backend.dto.OrderResponse;
import com.custommarket.backend.model.OrderStatus;
import com.custommarket.backend.model.PaymentStatus;
import com.custommarket.backend.repository.CategoryRepository;
import com.custommarket.backend.repository.DesignRepository;
import com.custommarket.backend.repository.OrderRepository;
import com.custommarket.backend.repository.PaymentRepository;
import com.custommarket.backend.repository.ProductRepository;
import com.custommarket.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private DesignRepository designRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private OrderService orderService;

    @InjectMocks
    private AdminDashboardService adminDashboardService;

    @Test
    void aggregatesCountsFromRepositoriesWithoutLoadingEntities() {
        when(userRepository.count()).thenReturn(12L);
        when(productRepository.count()).thenReturn(8L);
        when(categoryRepository.count()).thenReturn(4L);
        when(designRepository.count()).thenReturn(15L);
        when(orderRepository.count()).thenReturn(6L);
        when(orderRepository.countOrdersByStatus()).thenReturn(List.of(
                statusCount(OrderStatus.PENDING, 3L),
                statusCount(OrderStatus.CONFIRMED, 2L),
                statusCount(OrderStatus.SHIPPED, 1L)));
        when(paymentRepository.sumAmountByStatus(PaymentStatus.PAID)).thenReturn(new BigDecimal("239.94"));
        when(orderService.getRecentOrders()).thenReturn(List.of(orderResponse()));

        AdminDashboardResponse summary = adminDashboardService.getDashboardSummary();

        assertEquals(12L, summary.getTotalUsers());
        assertEquals(8L, summary.getTotalProducts());
        assertEquals(4L, summary.getTotalCategories());
        assertEquals(15L, summary.getTotalDesigns());
        assertEquals(6L, summary.getTotalOrders());
        assertEquals(3L, summary.getPendingOrders());
        assertEquals(2L, summary.getConfirmedOrders());
        assertEquals(0L, summary.getProcessingOrders());
        assertEquals(1L, summary.getShippedOrders());
        assertEquals(0L, summary.getDeliveredOrders());
        assertEquals(0L, summary.getCancelledOrders());
        assertEquals(0, summary.getTotalPaidAmount().compareTo(new BigDecimal("239.94")));
        assertEquals(1, summary.getRecentOrders().size());
        assertEquals(900L, summary.getRecentOrders().get(0).getId());
    }

    @Test
    void returnsZerosForEmptyDatabase() {
        AdminDashboardResponse summary = adminDashboardService.getDashboardSummary();

        assertEquals(0L, summary.getTotalUsers());
        assertEquals(0L, summary.getTotalProducts());
        assertEquals(0L, summary.getTotalCategories());
        assertEquals(0L, summary.getTotalDesigns());
        assertEquals(0L, summary.getTotalOrders());
        assertEquals(0L, summary.getPendingOrders());
        assertEquals(0L, summary.getConfirmedOrders());
        assertEquals(0L, summary.getProcessingOrders());
        assertEquals(0L, summary.getShippedOrders());
        assertEquals(0L, summary.getDeliveredOrders());
        assertEquals(0L, summary.getCancelledOrders());
        assertEquals(0, summary.getTotalPaidAmount().compareTo(BigDecimal.ZERO));
        assertTrue(summary.getRecentOrders().isEmpty());
    }

    @Test
    void defaultsMissingStatusesToZero() {
        when(orderRepository.countOrdersByStatus()).thenReturn(List.of(
                statusCount(OrderStatus.PENDING, 5L)));
        when(paymentRepository.sumAmountByStatus(PaymentStatus.PAID)).thenReturn(null);

        AdminDashboardResponse summary = adminDashboardService.getDashboardSummary();

        assertEquals(5L, summary.getPendingOrders());
        assertEquals(0L, summary.getConfirmedOrders());
        assertEquals(0L, summary.getProcessingOrders());
        assertEquals(0L, summary.getShippedOrders());
        assertEquals(0L, summary.getDeliveredOrders());
        assertEquals(0L, summary.getCancelledOrders());
        assertEquals(0, summary.getTotalPaidAmount().compareTo(BigDecimal.ZERO));
    }

    private OrderRepository.OrderStatusCount statusCount(OrderStatus status, long count) {
        return new OrderRepository.OrderStatusCount() {
            @Override
            public OrderStatus getStatus() {
                return status;
            }

            @Override
            public long getCount() {
                return count;
            }
        };
    }

    private OrderResponse orderResponse() {
        OrderItemResponse item = new OrderItemResponse(
                70L, 1L, "T-Shirt", null, 2,
                new BigDecimal("49.99"), new BigDecimal("99.98"), null);
        return new OrderResponse(
                900L, 7L, OrderStatus.PENDING, PaymentStatus.PENDING,
                new BigDecimal("119.97"), "221B Baker Street",
                List.of(item), null);
    }
}
