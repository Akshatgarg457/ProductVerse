package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.CartItemResponse;
import com.custommarket.backend.dto.CartResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.CartService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CartController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CartService cartService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    private CartItemResponse cartItem() {
        return new CartItemResponse(
                55L,
                1L,
                "T-Shirt",
                null,
                2,
                new BigDecimal("49.99"),
                new BigDecimal("99.98"),
                null
        );
    }

    @Test
    void getCartWithoutAuthReturns401() throws Exception {
        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getCartReturnsCartWithTotals() throws Exception {
        when(cartService.getCart()).thenReturn(
                new CartResponse(100L, 7L, List.of(cartItem()), new BigDecimal("119.97")));

        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].productName").value("T-Shirt"))
                .andExpect(jsonPath("$.items[0].subtotal").value(99.98))
                .andExpect(jsonPath("$.totalPrice").value(119.97));
    }

    @Test
    void addItemWithoutAuthReturns401() throws Exception {
        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":11,\"quantity\":2}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addItemReturnsCreated() throws Exception {
        when(cartService.addItem(any())).thenReturn(cartItem());

        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":11,\"quantity\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(55))
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.quantity").value(2));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addItemWithDesignIdReturnsCreatedWithDesign() throws Exception {
        when(cartService.addItem(any())).thenReturn(new CartItemResponse(
                55L, 1L, "T-Shirt", 11L, null, null, 31L, 1,
                new BigDecimal("49.99"), new BigDecimal("49.99"), null));

        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":11,\"quantity\":1,\"designId\":31}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.designId").value(31));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addItemWithNegativeDesignIdRejected() throws Exception {
        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":11,\"quantity\":1,\"designId\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.designId").exists());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addItemWithoutVariantIdRejected() throws Exception {
        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.variantId").exists());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addItemWithNegativeQuantityRejected() throws Exception {
        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":11,\"quantity\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.quantity").exists());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addItemRejectsMissingVariant() throws Exception {
        when(cartService.addItem(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product variant not found"));

        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":999,\"quantity\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product variant not found"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addItemRejectsInactiveProduct() throws Exception {
        when(cartService.addItem(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product is not active"));

        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":11,\"quantity\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Product is not active"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addItemWithZeroQuantityRejected() throws Exception {
        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":11,\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.quantity").exists());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addItemRejectsInsufficientStock() throws Exception {
        when(cartService.addItem(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Insufficient stock: only 10 available for this variant"));

        mockMvc.perform(post("/api/cart/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":11,\"quantity\":11}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Insufficient stock: only 10 available for this variant"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void updateItemReturnsUpdatedItem() throws Exception {
        when(cartService.updateItem(eq(55L), any()))
                .thenReturn(new CartItemResponse(
                        55L, 1L, "T-Shirt", null, 4,
                        new BigDecimal("49.99"), new BigDecimal("199.96"), null));

        mockMvc.perform(put("/api/cart/items/55")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(4))
                .andExpect(jsonPath("$.subtotal").value(199.96));
    }

    @Test
    void updateItemWithoutAuthReturns401() throws Exception {
        mockMvc.perform(put("/api/cart/items/55")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":4}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void removeItemReturns204() throws Exception {
        mockMvc.perform(delete("/api/cart/items/55"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void clearCartReturns204() throws Exception {
        mockMvc.perform(delete("/api/cart"))
                .andExpect(status().isNoContent());
    }
}
