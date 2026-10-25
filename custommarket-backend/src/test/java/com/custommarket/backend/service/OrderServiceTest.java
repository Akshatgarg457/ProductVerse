package com.custommarket.backend.service;

import com.custommarket.backend.dto.CreateOrderRequest;
import com.custommarket.backend.dto.OrderResponse;
import com.custommarket.backend.dto.OrderStatusUpdateRequest;
import com.custommarket.backend.model.Cart;
import com.custommarket.backend.model.CartItem;
import com.custommarket.backend.model.Design;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.model.Order;
import com.custommarket.backend.model.OrderItem;
import com.custommarket.backend.model.OrderStatus;
import com.custommarket.backend.model.PaymentStatus;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.Role;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.CartItemRepository;
import com.custommarket.backend.repository.CartRepository;
import com.custommarket.backend.repository.OrderItemRepository;
import com.custommarket.backend.repository.OrderRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private InventoryReservationService reservationService;

    @InjectMocks
    private OrderService orderService;

    private User user;
    private Cart cart;
    private Product product1;
    private Product product2;
    private CartItem item55;
    private CartItem item56;
    private List<CartItem> cartItems;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(7L);
        user.setUsername("john");
        user.setRole(Role.USER);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("john", null, List.of()));
        lenient().when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        product1 = new Product();
        product1.setId(1L);
        product1.setName("T-Shirt");
        product1.setActive(true);

        product2 = new Product();
        product2.setId(2L);
        product2.setName("Mug");
        product2.setActive(true);

        cart = new Cart();
        cart.setId(100L);
        cart.setUser(user);

        item55 = cartItem(55L, product1, 2, "49.99", null);
        item56 = cartItem(56L, product2, 1, "19.99", null);
        cartItems = List.of(item55, item56);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private CartItem cartItem(Long id, Product product, int quantity, String price, Design design) {
        CartItem cartItem = new CartItem();
        cartItem.setId(id);
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setDesign(design);
        cartItem.setQuantity(quantity);
        cartItem.setPrice(new BigDecimal(price));
        return cartItem;
    }

    private Order order(Long id, OrderStatus status) {
        Order order = new Order();
        order.setId(id);
        order.setUser(user);
        order.setStatus(status);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setTotalAmount(new BigDecimal("119.97"));
        order.setShippingAddress("221B Baker Street");
        return order;
    }

    private void stubSuccessfulCheckout() {
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(100L)).thenReturn(cartItems);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            saved.setId(900L);
            return saved;
        });
        when(orderItemRepository.save(any(OrderItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void checkoutCreatesPendingOrderWithDatabaseTotals() {
        stubSuccessfulCheckout();

        OrderResponse response = orderService.checkout(new CreateOrderRequest("221B Baker Street"));

        assertEquals(900L, response.getId());
        assertEquals(7L, response.getUserId());
        assertEquals(OrderStatus.PENDING, response.getStatus());
        assertEquals(PaymentStatus.PENDING, response.getPaymentStatus());
        assertEquals("221B Baker Street", response.getShippingAddress());
        assertEquals(0, response.getTotalAmount().compareTo(new BigDecimal("119.97")));
        assertEquals(2, response.getItems().size());
        assertEquals(0, response.getItems().get(0).getSubtotal().compareTo(new BigDecimal("99.98")));
        assertEquals(0, response.getItems().get(1).getSubtotal().compareTo(new BigDecimal("19.99")));

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());
        assertEquals(OrderStatus.PENDING, orderCaptor.getValue().getStatus());
        assertEquals(0, orderCaptor.getValue().getTotalAmount().compareTo(new BigDecimal("119.97")));
    }

    @Test
    void checkoutStoresPriceSnapshotsAndDesignReferences() {
        Design design = new Design();
        design.setId(50L);
        design.setName("My Design");
        design.setVisibility(DesignVisibility.PRIVATE);
        item55.setDesign(design);

        stubSuccessfulCheckout();

        orderService.checkout(new CreateOrderRequest("221B Baker Street"));

        ArgumentCaptor<OrderItem> itemCaptor = ArgumentCaptor.forClass(OrderItem.class);
        verify(orderItemRepository, org.mockito.Mockito.times(2)).save(itemCaptor.capture());

        OrderItem first = itemCaptor.getAllValues().get(0);
        assertEquals(1L, first.getProduct().getId());
        assertEquals(50L, first.getDesign().getId());
        assertEquals(2, first.getQuantity());
        assertEquals(0, first.getPrice().compareTo(new BigDecimal("49.99")));

        OrderItem second = itemCaptor.getAllValues().get(1);
        assertEquals(2L, second.getProduct().getId());
        assertEquals(1, second.getQuantity());
        assertEquals(0, second.getPrice().compareTo(new BigDecimal("19.99")));
    }

    @Test
    void checkoutClearsCartAfterSuccess() {
        stubSuccessfulCheckout();

        orderService.checkout(new CreateOrderRequest("221B Baker Street"));

        verify(cartItemRepository).deleteAll(cartItems);
    }

    @Test
    void checkoutRejectsMissingCart() {
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.checkout(new CreateOrderRequest("221B Baker Street")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Cart is empty", exception.getReason());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void checkoutRejectsCartWithoutItems() {
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(100L)).thenReturn(List.of());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.checkout(new CreateOrderRequest("221B Baker Street")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Cart is empty", exception.getReason());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void checkoutRejectsInactiveProduct() {
        product2.setActive(false);
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(100L)).thenReturn(cartItems);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.checkout(new CreateOrderRequest("221B Baker Street")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Product is not active", exception.getReason());
        verify(orderRepository, never()).save(any());
        verify(cartItemRepository, never()).deleteAll(any());
    }

    @Test
    void checkoutKeepsCartWhenOrderItemPersistenceFails() {
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(100L)).thenReturn(cartItems);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            saved.setId(900L);
            return saved;
        });
        when(orderItemRepository.save(any(OrderItem.class)))
                .thenReturn(new OrderItem())
                .thenThrow(new RuntimeException("database failure"));

        assertThrows(RuntimeException.class,
                () -> orderService.checkout(new CreateOrderRequest("221B Baker Street")));

        verify(cartItemRepository, never()).deleteAll(any());
    }

    @Test
    void checkoutIsNaturallyIdempotentBecauseCartIsEmptied() {
        stubSuccessfulCheckout();

        orderService.checkout(new CreateOrderRequest("221B Baker Street"));

        when(cartItemRepository.findByCartId(100L)).thenReturn(List.of());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.checkout(new CreateOrderRequest("221B Baker Street")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(orderRepository, org.mockito.Mockito.times(1)).save(any(Order.class));
    }

    @Test
    void getOrderHistoryReturnsOrdersWithItems() {
        Order order = order(900L, OrderStatus.CONFIRMED);
        OrderItem orderItem = orderItem(70L, order, product1, 2, "49.99");

        when(orderRepository.findByUserId(7L)).thenReturn(List.of(order));
        when(orderItemRepository.findByOrderId(900L)).thenReturn(List.of(orderItem));

        List<OrderResponse> history = orderService.getOrderHistory();

        assertEquals(1, history.size());
        assertEquals(900L, history.get(0).getId());
        assertEquals(OrderStatus.CONFIRMED, history.get(0).getStatus());
        assertEquals(1, history.get(0).getItems().size());
        assertEquals("T-Shirt", history.get(0).getItems().get(0).getProductName());
    }

    @Test
    void getOrderReturnsOwnedOrderDetails() {
        Order order = order(900L, OrderStatus.PENDING);
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(900L)).thenReturn(List.of(
                orderItem(70L, order, product1, 2, "49.99")));

        OrderResponse response = orderService.getOrder(900L);

        assertEquals(900L, response.getId());
        assertEquals("221B Baker Street", response.getShippingAddress());
        assertEquals(0, response.getTotalAmount().compareTo(new BigDecimal("119.97")));
    }

    @Test
    void getOrderRejectsMissingOrder() {
        when(orderRepository.findByIdAndUserId(999L, 7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.getOrder(999L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getOrderRejectsAnotherUsersOrder() {
        when(orderRepository.findByIdAndUserId(901L, 7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.getOrder(901L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Order not found", exception.getReason());
    }

    @Test
    void cancelOrderCancelsPendingOrder() {
        Order order = order(900L, OrderStatus.PENDING);
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(900L)).thenReturn(List.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.cancelOrder(900L);

        assertEquals(OrderStatus.CANCELLED, response.getStatus());
    }

    @Test
    void cancelOrderCancelsConfirmedOrder() {
        Order order = order(900L, OrderStatus.CONFIRMED);
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(900L)).thenReturn(List.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.cancelOrder(900L);

        assertEquals(OrderStatus.CANCELLED, response.getStatus());
    }

    @Test
    void cancelOrderRejectsProcessingOrder() {
        Order order = order(900L, OrderStatus.PROCESSING);
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.cancelOrder(900L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("PROCESSING"));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancelOrderRejectsDeliveredOrder() {
        Order order = order(900L, OrderStatus.DELIVERED);
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.cancelOrder(900L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void cancelOrderRejectsAlreadyCancelledOrder() {
        Order order = order(900L, OrderStatus.CANCELLED);
        when(orderRepository.findByIdAndUserId(900L, 7L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.cancelOrder(900L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void cancelOrderRejectsMissingOrder() {
        when(orderRepository.findByIdAndUserId(999L, 7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.cancelOrder(999L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getAllOrdersReturnsAllOrdersForAdmin() {
        Order order = order(900L, OrderStatus.PENDING);
        when(orderRepository.findAll()).thenReturn(List.of(order));
        when(orderItemRepository.findByOrderId(900L)).thenReturn(List.of());

        List<OrderResponse> all = orderService.getAllOrders();

        assertEquals(1, all.size());
        assertEquals(900L, all.get(0).getId());
    }

    @Test
    void getAllOrdersWithStatusFilterUsesStatusQuery() {
        Order order = order(901L, OrderStatus.SHIPPED);
        when(orderRepository.findByStatus(OrderStatus.SHIPPED)).thenReturn(List.of(order));
        when(orderItemRepository.findByOrderId(901L)).thenReturn(List.of());

        List<OrderResponse> filtered = orderService.getAllOrders(OrderStatus.SHIPPED);

        assertEquals(1, filtered.size());
        assertEquals(901L, filtered.get(0).getId());
        assertEquals(OrderStatus.SHIPPED, filtered.get(0).getStatus());
        verify(orderRepository, never()).findAll();
    }

    @Test
    void getOrderByIdReturnsOrderForAdmin() {
        Order order = order(900L, OrderStatus.SHIPPED);
        when(orderRepository.findById(900L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(900L)).thenReturn(List.of(
                orderItem(70L, order, product1, 2, "49.99")));

        OrderResponse response = orderService.getOrderById(900L);

        assertEquals(900L, response.getId());
        assertEquals(OrderStatus.SHIPPED, response.getStatus());
        assertEquals(1, response.getItems().size());
    }

    @Test
    void getOrderByIdRejectsMissingOrder() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.getOrderById(999L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Order not found", exception.getReason());
    }

    @Test
    void updateOrderStatusMovesPendingToConfirmed() {
        Order order = order(900L, OrderStatus.PENDING);
        when(orderRepository.findById(900L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(900L)).thenReturn(List.of());
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.updateOrderStatus(900L, new OrderStatusUpdateRequest(OrderStatus.CONFIRMED));

        assertEquals(OrderStatus.CONFIRMED, response.getStatus());
    }

    @Test
    void updateOrderStatusRejectsSkippingTransitions() {
        Order order = order(900L, OrderStatus.PENDING);
        when(orderRepository.findById(900L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.updateOrderStatus(900L, new OrderStatusUpdateRequest(OrderStatus.SHIPPED)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Cannot change order status from PENDING to SHIPPED", exception.getReason());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void updateOrderStatusRejectsSameStatus() {
        Order order = order(900L, OrderStatus.CONFIRMED);
        when(orderRepository.findById(900L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.updateOrderStatus(900L, new OrderStatusUpdateRequest(OrderStatus.CONFIRMED)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void updateOrderStatusRejectsMissingOrder() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.updateOrderStatus(999L, new OrderStatusUpdateRequest(OrderStatus.CONFIRMED)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private OrderItem orderItem(Long id, Order order, Product product, int quantity, String price) {
        OrderItem item = new OrderItem();
        item.setId(id);
        item.setOrder(order);
        item.setProduct(product);
        item.setQuantity(quantity);
        item.setPrice(new BigDecimal(price));
        return item;
    }
}
