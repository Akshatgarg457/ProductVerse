package com.custommarket.backend.service;

import com.custommarket.backend.dto.AdminDashboardResponse;
import com.custommarket.backend.model.OrderStatus;
import com.custommarket.backend.model.PaymentStatus;
import com.custommarket.backend.repository.CategoryRepository;
import com.custommarket.backend.repository.DesignRepository;
import com.custommarket.backend.repository.OrderRepository;
import com.custommarket.backend.repository.PaymentRepository;
import com.custommarket.backend.repository.ProductRepository;
import com.custommarket.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final DesignRepository designRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final OrderService orderService;

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboardSummary() {
        Map<OrderStatus, Long> statusCounts = new EnumMap<>(OrderStatus.class);
        for (OrderRepository.OrderStatusCount row : orderRepository.countOrdersByStatus()) {
            statusCounts.put(row.getStatus(), row.getCount());
        }

        BigDecimal paidTotal = paymentRepository.sumAmountByStatus(PaymentStatus.PAID);

        return new AdminDashboardResponse(
                userRepository.count(),
                productRepository.count(),
                categoryRepository.count(),
                designRepository.count(),
                orderRepository.count(),
                statusCounts.getOrDefault(OrderStatus.PENDING, 0L),
                statusCounts.getOrDefault(OrderStatus.CONFIRMED, 0L),
                statusCounts.getOrDefault(OrderStatus.PROCESSING, 0L),
                statusCounts.getOrDefault(OrderStatus.SHIPPED, 0L),
                statusCounts.getOrDefault(OrderStatus.DELIVERED, 0L),
                statusCounts.getOrDefault(OrderStatus.CANCELLED, 0L),
                paidTotal != null ? paidTotal : BigDecimal.ZERO,
                orderService.getRecentOrders()
        );
    }
}
