package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.ProductResponse;
import com.custommarket.backend.dto.ProductVariantResponse;
import com.custommarket.backend.dto.VoteRankingResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.MarketplaceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = MarketplaceController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class MarketplaceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MarketplaceService marketplaceService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void getMarketplaceProductsIsPublic() throws Exception {
        when(marketplaceService.getMarketplaceProducts(null, null, null, null, null))
                .thenReturn(List.of(sampleProduct()));

        mockMvc.perform(get("/api/marketplace/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Classic Tee"));
    }

    @Test
    void getMarketplaceProductsPassesFilters() throws Exception {
        when(marketplaceService.getMarketplaceProducts(2L, "tee",
                new BigDecimal("10.00"), new BigDecimal("20.00"), "price_asc"))
                .thenReturn(List.of(sampleProduct()));

        mockMvc.perform(get("/api/marketplace/products")
                        .param("categoryId", "2")
                        .param("search", "tee")
                        .param("minPrice", "10.00")
                        .param("maxPrice", "20.00")
                        .param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Classic Tee"));
    }

    @Test
    void getMarketplaceProductsRejectsInvalidSort() throws Exception {
        when(marketplaceService.getMarketplaceProducts(null, null, null, null, "bogus"))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Invalid sort option. Allowed values: price_asc, price_desc, name_asc, name_desc"));

        mockMvc.perform(get("/api/marketplace/products").param("sort", "bogus"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMarketplaceProductDetailsIsPublic() throws Exception {
        when(marketplaceService.getMarketplaceProductDetails(1L)).thenReturn(sampleProduct());

        mockMvc.perform(get("/api/marketplace/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getMarketplaceProductDetailsHidesInactiveProduct() throws Exception {
        when(marketplaceService.getMarketplaceProductDetails(1L)).thenThrow(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        mockMvc.perform(get("/api/marketplace/products/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product not found"));
    }

    @Test
    void getMarketplaceVariantsIsPublic() throws Exception {
        ProductVariantResponse variant = new ProductVariantResponse(10L, 1L, "Red", "M",
                new BigDecimal("19.99"), 5, "url", LocalDateTime.now(), LocalDateTime.now());
        when(marketplaceService.getMarketplaceVariants(1L)).thenReturn(List.of(variant));

        mockMvc.perform(get("/api/marketplace/products/1/variants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].color").value("Red"));
    }

    @Test
    void getMarketplaceProductsByCategoryIsPublic() throws Exception {
        when(marketplaceService.getMarketplaceProductsByCategory(2L)).thenReturn(List.of(sampleProduct()));

        mockMvc.perform(get("/api/marketplace/categories/2/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categoryId").value(2));
    }

    @Test
    void searchMarketplaceProductsIsPublic() throws Exception {
        when(marketplaceService.searchMarketplaceProducts("tee")).thenReturn(List.of(sampleProduct()));

        mockMvc.perform(get("/api/marketplace/products/search").param("name", "tee"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Classic Tee"));
    }

    @Test
    void getMarketplaceDesignsIsPublic() throws Exception {
        DesignResponse design = new DesignResponse(50L, "Cool Tee", "{\"objects\":[]}", "thumb",
                DesignVisibility.COMMUNITY, 8L, "alice", 1L, "Classic Tee", null,
                LocalDateTime.now(), LocalDateTime.now());
        when(marketplaceService.getMarketplaceDesigns(null)).thenReturn(List.of(design));

        mockMvc.perform(get("/api/marketplace/designs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].visibility").value("COMMUNITY"));
    }

    @Test
    void getTopProductsIsPublic() throws Exception {
        when(marketplaceService.getTopProducts()).thenReturn(List.of(
                new VoteRankingResponse("PRODUCT", 2L, "Mug", 7)));

        mockMvc.perform(get("/api/marketplace/products/top"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].targetType").value("PRODUCT"))
                .andExpect(jsonPath("$[0].voteCount").value(7));
    }

    @Test
    void getVotingRankingsIsPublic() throws Exception {
        when(marketplaceService.getVotingRankings()).thenReturn(List.of(
                new VoteRankingResponse("PRODUCT", 2L, "Mug", 7),
                new VoteRankingResponse("DESIGN", 9L, "Design D", 5)));

        mockMvc.perform(get("/api/marketplace/voting"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].targetType").value("PRODUCT"))
                .andExpect(jsonPath("$[1].targetType").value("DESIGN"));
    }

    @Test
    void getProductVotingSummaryIsPublic() throws Exception {
        when(marketplaceService.getProductVotingSummary(1L))
                .thenReturn(new VoteRankingResponse("PRODUCT", 1L, "Classic Tee", 12));

        mockMvc.perform(get("/api/marketplace/voting/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetName").value("Classic Tee"))
                .andExpect(jsonPath("$.voteCount").value(12));
    }

    private ProductResponse sampleProduct() {
        return new ProductResponse(1L, "Classic Tee", "Description", new BigDecimal("19.99"),
                "https://img/url", true, true, 2L, "T-Shirts", LocalDateTime.now(), LocalDateTime.now());
    }
}
