package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.OrderItemResponse;
import com.custommarket.backend.dto.OrderResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.model.OrderStatus;
import com.custommarket.backend.model.PaymentStatus;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.OrderService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = OrderController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    private OrderResponse orderResponse(OrderStatus status) {
        OrderItemResponse item = new OrderItemResponse(
                70L, 1L, "T-Shirt", null, 2,
                new BigDecimal("49.99"), new BigDecimal("99.98"), null);
        return new OrderResponse(
                900L, 7L, status, PaymentStatus.PENDING,
                new BigDecimal("119.97"), "221B Baker Street",
                List.of(item), null);
    }

    @Test
    void checkoutWithoutAuthReturns401() throws Exception {
        mockMvc.perform(post("/api/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shippingAddress\":\"221B Baker Street\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void checkoutReturnsCreatedOrder() throws Exception {
        when(orderService.checkout(any())).thenReturn(orderResponse(OrderStatus.PENDING));

        mockMvc.perform(post("/api/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shippingAddress\":\"221B Baker Street\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(900))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(119.97))
                .andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void checkoutBlankAddressRejected() throws Exception {
        mockMvc.perform(post("/api/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shippingAddress\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.shippingAddress").exists());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void checkoutRejectsEmptyCart() throws Exception {
        when(orderService.checkout(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty"));

        mockMvc.perform(post("/api/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shippingAddress\":\"221B Baker Street\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cart is empty"));
    }

    @Test
    void getOrdersWithoutAuthReturns401() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getOrdersReturnsHistory() throws Exception {
        when(orderService.getOrderHistory()).thenReturn(List.of(orderResponse(OrderStatus.PENDING)));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(900))
                .andExpect(jsonPath("$[0].totalAmount").value(119.97));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getOrderReturnsDetails() throws Exception {
        when(orderService.getOrder(900L)).thenReturn(orderResponse(OrderStatus.PENDING));

        mockMvc.perform(get("/api/orders/900"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(900))
                .andExpect(jsonPath("$.shippingAddress").value("221B Baker Street"))
                .andExpect(jsonPath("$.items[0].productName").value("T-Shirt"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getOrderRejectsMissingOrder() throws Exception {
        when(orderService.getOrder(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        mockMvc.perform(get("/api/orders/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Order not found"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void cancelOrderReturnsCancelledOrder() throws Exception {
        when(orderService.cancelOrder(900L)).thenReturn(orderResponse(OrderStatus.CANCELLED));

        mockMvc.perform(patch("/api/orders/900/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void cancelOrderRejectsShippedOrder() throws Exception {
        when(orderService.cancelOrder(900L))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order cannot be cancelled in status SHIPPED"));

        mockMvc.perform(patch("/api/orders/900/cancel"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Order cannot be cancelled in status SHIPPED"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void adminOrderListForbiddenForRegularUser() throws Exception {
        mockMvc.perform(get("/api/admin/orders"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminOrderListAllowedForAdmin() throws Exception {
        when(orderService.getAllOrders((OrderStatus) null))
                .thenReturn(List.of(orderResponse(OrderStatus.PENDING)));

        mockMvc.perform(get("/api/admin/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void adminStatusUpdateForbiddenForRegularUser() throws Exception {
        mockMvc.perform(patch("/api/admin/orders/900/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminStatusUpdateAllowedForAdmin() throws Exception {
        when(orderService.updateOrderStatus(eq(900L), any()))
                .thenReturn(orderResponse(OrderStatus.CONFIRMED));

        mockMvc.perform(patch("/api/admin/orders/900/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminStatusUpdateRejectsUnknownStatusValue() throws Exception {
        mockMvc.perform(patch("/api/admin/orders/900/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"BOGUS\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void adminGetOrderForbiddenForRegularUser() throws Exception {
        mockMvc.perform(get("/api/admin/orders/900"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminGetOrderAllowedForAdmin() throws Exception {
        when(orderService.getOrderById(900L)).thenReturn(orderResponse(OrderStatus.PROCESSING));

        mockMvc.perform(get("/api/admin/orders/900"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(900))
                .andExpect(jsonPath("$.status").value("PROCESSING"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminOrderListWithStatusFilterReturnsFiltered() throws Exception {
        when(orderService.getAllOrders(OrderStatus.CONFIRMED))
                .thenReturn(List.of(orderResponse(OrderStatus.CONFIRMED)));

        mockMvc.perform(get("/api/admin/orders").param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminOrderListRejectsInvalidStatusParameter() throws Exception {
        mockMvc.perform(get("/api/admin/orders").param("status", "BOGUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'status'"));
    }
}
