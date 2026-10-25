package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.ProductRequest;
import com.custommarket.backend.dto.ProductResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.DesignService;
import com.custommarket.backend.service.ProductService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProductController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private DesignService designService;

    @Test
    void getActiveProductsIsPublic() throws Exception {
        when(productService.getActiveProducts()).thenReturn(List.of(sampleProduct()));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Classic Tee"));
    }

    @Test
    void getProductByIdIsPublic() throws Exception {
        when(productService.getProductById(1L)).thenReturn(sampleProduct());

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(10));
    }

    @Test
    void getProductByIdReturnsNotFound() throws Exception {
        when(productService.getProductById(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product not found"));
    }

    @Test
    void searchProductsIsPublic() throws Exception {
        when(productService.searchProductsByName("tee")).thenReturn(List.of(sampleProduct()));

        mockMvc.perform(get("/api/products/search").param("name", "tee"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Classic Tee"));
    }

    @Test
    void getProductsByCategoryIsPublic() throws Exception {
        when(productService.getProductsByCategory(10L)).thenReturn(List.of(sampleProduct()));

        mockMvc.perform(get("/api/products/category/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void getProductDesignsIsPublicAndShowsOnlyCommunityDesigns() throws Exception {
        when(designService.getDesignsForProduct(1L)).thenReturn(List.of(sampleDesign()));

        mockMvc.perform(get("/api/products/1/designs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].visibility").value("COMMUNITY"));
    }

    @Test
    void createProductWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson()))
                .andExpect(status().isUnauthorized());

        verify(productService, never()).createProduct(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void createProductAsUserReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson()))
                .andExpect(status().isForbidden());

        verify(productService, never()).createProduct(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProductAsAdminReturnsCreated() throws Exception {
        when(productService.createProduct(any(ProductRequest.class))).thenReturn(sampleProduct());

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProductRejectsBlankName() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"  ","basePrice":19.99,"categoryId":10}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").value("Product name is required"));

        verify(productService, never()).createProduct(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProductRejectsNegativePrice() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Classic Tee","basePrice":-1.00,"categoryId":10}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.basePrice").value("Base price cannot be negative"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProductRequiresCategory() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Classic Tee","basePrice":19.99}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.categoryId").value("Category is required"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateProductAsUserReturnsForbidden() throws Exception {
        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProductAsAdminReturnsOk() throws Exception {
        when(productService.updateProduct(eq(1L), any(ProductRequest.class))).thenReturn(sampleProduct());

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Classic Tee"));
    }

    @Test
    void deactivateProductWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deactivateProductAsAdminReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());

        verify(productService).deactivateProduct(1L);
    }

    private String validProductJson() {
        return """
                {"name":"Classic Tee","description":"Cotton t-shirt","basePrice":19.99,"categoryId":10}
                """;
    }

    private ProductResponse sampleProduct() {
        return new ProductResponse(
                1L,
                "Classic Tee",
                "Cotton t-shirt",
                new BigDecimal("19.99"),
                null,
                true,
                true,
                10L,
                "T-Shirts",
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }

    private DesignResponse sampleDesign() {
        return new DesignResponse(
                50L,
                "My Tee Design",
                "{\"objects\":[]}",
                "https://img/thumb",
                DesignVisibility.COMMUNITY,
                7L,
                "john",
                1L,
                "Classic Tee",
                null,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }
}
