package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.ProductVariantRequest;
import com.custommarket.backend.dto.ProductVariantResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.ProductVariantService;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProductVariantController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class ProductVariantControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductVariantService productVariantService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void getVariantsIsPublic() throws Exception {
        when(productVariantService.getVariantsForProduct(1L)).thenReturn(List.of(sampleVariant()));

        mockMvc.perform(get("/api/products/1/variants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].color").value("Black"))
                .andExpect(jsonPath("$[0].size").value("M"));
    }

    @Test
    void createVariantWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/products/1/variants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVariantJson()))
                .andExpect(status().isUnauthorized());

        verify(productVariantService, never()).createVariant(any(), any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void createVariantAsUserReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/products/1/variants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVariantJson()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createVariantAsAdminReturnsCreated() throws Exception {
        when(productVariantService.createVariant(eq(1L), any(ProductVariantRequest.class)))
                .thenReturn(sampleVariant());

        mockMvc.perform(post("/api/products/1/variants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVariantJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(20));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createVariantRejectsNegativeStock() throws Exception {
        mockMvc.perform(post("/api/products/1/variants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"color":"Black","size":"M","price":24.99,"stock":-1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.stock").value("Stock cannot be negative"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createVariantRejectsNegativePrice() throws Exception {
        mockMvc.perform(post("/api/products/1/variants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"color":"Black","price":-2.00,"stock":10}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.price").value("Price cannot be negative"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateVariantAsAdminReturnsOk() throws Exception {
        when(productVariantService.updateVariant(eq(1L), eq(20L), any(ProductVariantRequest.class)))
                .thenReturn(sampleVariant());

        mockMvc.perform(put("/api/products/1/variants/20")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVariantJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateVariantReturnsNotFound() throws Exception {
        when(productVariantService.updateVariant(eq(1L), eq(99L), any(ProductVariantRequest.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product variant not found"));

        mockMvc.perform(put("/api/products/1/variants/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVariantJson()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product variant not found"));
    }

    private String validVariantJson() {
        return """
                {"color":"Black","size":"M","price":24.99,"stock":12}
                """;
    }

    private ProductVariantResponse sampleVariant() {
        return new ProductVariantResponse(
                20L,
                1L,
                "Black",
                "M",
                new BigDecimal("24.99"),
                12,
                null,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }
}
