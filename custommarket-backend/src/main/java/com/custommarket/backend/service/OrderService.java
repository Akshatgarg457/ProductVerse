package com.custommarket.backend.service;

import com.custommarket.backend.dto.CreateOrderRequest;
import com.custommarket.backend.dto.OrderItemResponse;
import com.custommarket.backend.dto.OrderResponse;
import com.custommarket.backend.dto.OrderStatusUpdateRequest;
import com.custommarket.backend.model.Cart;
import com.custommarket.backend.model.CartItem;
import com.custommarket.backend.model.Order;
import com.custommarket.backend.model.OrderItem;
import com.custommarket.backend.model.OrderStatus;
import com.custommarket.backend.model.PaymentStatus;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.CartItemRepository;
import com.custommarket.backend.repository.CartRepository;
import com.custommarket.backend.repository.OrderItemRepository;
import com.custommarket.backend.repository.OrderRepository;
import com.custommarket.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OrderService {

    // Orders can only move forward through the lifecycle, plus cancellation before processing starts
    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.PENDING, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, EnumSet.of(OrderStatus.SHIPPED),
            OrderStatus.SHIPPED, EnumSet.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, EnumSet.noneOf(OrderStatus.class),
            OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class)
    );

    private static final Set<OrderStatus> CANCELLABLE_STATUSES =
            EnumSet.of(OrderStatus.PENDING, OrderStatus.CONFIRMED);

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final InventoryReservationService reservationService;

    @Transactional
    public OrderResponse checkout(CreateOrderRequest request) {
        User user = getAuthenticatedUser();

        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty"));
        List<CartItem> cartItems = cartItemRepository.findByCartId(cart.getId());
        if (cartItems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty");
        }

        cartItems.forEach(this::assertProductPurchasable);

        Order order = new Order();
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setShippingAddress(request.getShippingAddress());
        order.setTotalAmount(calculateTotal(cartItems));
        Order savedOrder = orderRepository.save(order);

        List<OrderItem> savedItems = new ArrayList<>();
        for (CartItem cartItem : cartItems) {
            savedItems.add(orderItemRepository.save(toOrderItem(savedOrder, cartItem)));
        }

        // Runs inside the same transaction: if anything above failed, the cart is left untouched
        reservationService.reserveForOrder(savedOrder, cartItems);
        cartItemRepository.deleteAll(cartItems);

        return toOrderResponse(savedOrder, savedItems);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrderHistory() {
        User user = getAuthenticatedUser();
        return orderRepository.findByUserId(user.getId())
                .stream()
                .map(order -> toOrderResponse(order, orderItemRepository.findByOrderId(order.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {
        Order order = findOwnedOrder(orderId);
        return toOrderResponse(order, orderItemRepository.findByOrderId(order.getId()));
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId) {
        Order order = findOwnedOrder(orderId);

        if (!CANCELLABLE_STATUSES.contains(order.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Order cannot be cancelled in status " + order.getStatus());
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order saved = orderRepository.save(order);
        return toOrderResponse(saved, orderItemRepository.findByOrderId(order.getId()));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return getAllOrders(null);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders(OrderStatus status) {
        List<Order> orders = (status == null)
                ? orderRepository.findAll()
                : orderRepository.findByStatus(status);
        return orders.stream()
                .map(order -> toOrderResponse(order, orderItemRepository.findByOrderId(order.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return toOrderResponse(order, orderItemRepository.findByOrderId(order.getId()));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getRecentOrders() {
        return orderRepository.findTop5ByOrderByCreatedAtDesc()
                .stream()
                .map(order -> toOrderResponse(order, orderItemRepository.findByOrderId(order.getId())))
                .toList();
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatusUpdateRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        OrderStatus current = order.getStatus();
        Set<OrderStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(OrderStatus.class));
        if (!allowed.contains(request.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot change order status from " + current + " to " + request.getStatus());
        }

        order.setStatus(request.getStatus());
        Order saved = orderRepository.save(order);
        return toOrderResponse(saved, orderItemRepository.findByOrderId(order.getId()));
    }

    private void assertProductPurchasable(CartItem cartItem) {
        Product product = cartItem.getProduct();
        if (product == null || Boolean.FALSE.equals(product.getActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product is not active");
        }
    }

    private OrderItem toOrderItem(Order order, CartItem cartItem) {
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(cartItem.getProduct());
        item.setDesign(cartItem.getDesign());
        item.setQuantity(cartItem.getQuantity());
        item.setPrice(cartItem.getPrice());
        return item;
    }

    private BigDecimal calculateTotal(List<CartItem> cartItems) {
        return cartItems.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Order findOwnedOrder(Long orderId) {
        User user = getAuthenticatedUser();
        // Orders belonging to other users are treated as non-existent
        return orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private OrderResponse toOrderResponse(Order order, List<OrderItem> items) {
        List<OrderItemResponse> itemResponses = items.stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProduct() != null ? item.getProduct().getId() : null,
                        item.getProduct() != null ? item.getProduct().getName() : null,
                        item.getVariant() != null ? item.getVariant().getId() : null,
                        item.getVariant() != null ? item.getVariant().getColor() : null,
                        item.getVariant() != null ? item.getVariant().getSize() : null,
                        item.getDesign() != null ? item.getDesign().getId() : null,
                        item.getQuantity(),
                        item.getPrice(),
                        item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())),
                        item.getCreatedAt()
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getUser() != null ? order.getUser().getId() : null,
                order.getStatus(),
                order.getPaymentStatus(),
                order.getTotalAmount(),
                order.getShippingAddress(),
                itemResponses,
                order.getCreatedAt()
        );
    }
}
