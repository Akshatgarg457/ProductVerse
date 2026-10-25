package com.custommarket.backend.service;

import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.ProductResponse;
import com.custommarket.backend.dto.ProductVariantResponse;
import com.custommarket.backend.dto.VoteRankingResponse;
import com.custommarket.backend.repository.CategoryRepository;
import com.custommarket.backend.repository.ProductVoteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarketplaceServiceTest {

    @Mock
    private ProductService productService;

    @Mock
    private ProductVariantService productVariantService;

    @Mock
    private DesignService designService;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductVoteRepository productVoteRepository;

    @InjectMocks
    private MarketplaceService marketplaceService;

    @Test
    void getMarketplaceProductsFiltersByCategory() {
        when(categoryRepository.existsById(2L)).thenReturn(true);
        when(productService.getActiveProducts()).thenReturn(List.of(
                product(1L, "Tee", "19.99", 2L),
                product(2L, "Mug", "9.99", 3L)
        ));

        List<ProductResponse> result = marketplaceService.getMarketplaceProducts(2L, null, null, null, null);

        assertEquals(1, result.size());
        assertEquals("Tee", result.get(0).getName());
    }

    @Test
    void getMarketplaceProductsRejectsMissingCategory() {
        when(categoryRepository.existsById(99L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> marketplaceService.getMarketplaceProducts(99L, null, null, null, null)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Category not found", exception.getReason());
    }

    @Test
    void getMarketplaceProductsFiltersBySearchCaseInsensitive() {
        when(productService.getActiveProducts()).thenReturn(List.of(
                product(1L, "Classic Tee", "19.99", 2L),
                product(2L, "Coffee Mug", "9.99", 3L)
        ));

        List<ProductResponse> result = marketplaceService.getMarketplaceProducts(
                null, "TEE", null, null, null);

        assertEquals(1, result.size());
        assertEquals("Classic Tee", result.get(0).getName());
    }

    @Test
    void getMarketplaceProductsFiltersByPriceRange() {
        when(productService.getActiveProducts()).thenReturn(List.of(
                product(1L, "Cheap", "5.00", 2L),
                product(2L, "Mid", "15.00", 2L),
                product(3L, "Pricey", "50.00", 2L)
        ));

        List<ProductResponse> result = marketplaceService.getMarketplaceProducts(
                null, null, new BigDecimal("10.00"), new BigDecimal("20.00"), null);

        assertEquals(1, result.size());
        assertEquals("Mid", result.get(0).getName());
    }

    @Test
    void getMarketplaceProductsRejectsNegativeMinPrice() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> marketplaceService.getMarketplaceProducts(
                        null, null, new BigDecimal("-1"), null, null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void getMarketplaceProductsRejectsMinGreaterThanMax() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> marketplaceService.getMarketplaceProducts(
                        null, null, new BigDecimal("50.00"), new BigDecimal("10.00"), null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Minimum price cannot be greater than maximum price", exception.getReason());
    }

    @Test
    void getMarketplaceProductsSortsByPriceAscending() {
        when(productService.getActiveProducts()).thenReturn(List.of(
                product(1L, "B", "20.00", 2L),
                product(2L, "A", "10.00", 2L)
        ));

        List<ProductResponse> result = marketplaceService.getMarketplaceProducts(
                null, null, null, null, "price_asc");

        assertEquals(List.of(2L, 1L), result.stream().map(ProductResponse::getId).toList());
    }

    @Test
    void getMarketplaceProductsSortsByPriceDescending() {
        when(productService.getActiveProducts()).thenReturn(List.of(
                product(1L, "B", "10.00", 2L),
                product(2L, "A", "20.00", 2L)
        ));

        List<ProductResponse> result = marketplaceService.getMarketplaceProducts(
                null, null, null, null, "price_desc");

        assertEquals(List.of(2L, 1L), result.stream().map(ProductResponse::getId).toList());
    }

    @Test
    void getMarketplaceProductsSortsByNameCaseInsensitive() {
        when(productService.getActiveProducts()).thenReturn(List.of(
                product(1L, "banana", "10.00", 2L),
                product(2L, "Apple", "10.00", 2L)
        ));

        List<ProductResponse> result = marketplaceService.getMarketplaceProducts(
                null, null, null, null, "name_asc");

        assertEquals("Apple", result.get(0).getName());
        assertEquals("banana", result.get(1).getName());
    }

    @Test
    void getMarketplaceProductsRejectsInvalidSort() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> marketplaceService.getMarketplaceProducts(null, null, null, null, "bogus")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void getMarketplaceProductDetailsReturnsActiveProduct() {
        when(productService.getProductById(1L)).thenReturn(product(1L, "Tee", "19.99", 2L));

        ProductResponse result = marketplaceService.getMarketplaceProductDetails(1L);

        assertEquals(1L, result.getId());
    }

    @Test
    void getMarketplaceProductDetailsRejectsInactiveProduct() {
        ProductResponse inactive = product(1L, "Tee", "19.99", 2L);
        inactive.setActive(false);
        when(productService.getProductById(1L)).thenReturn(inactive);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> marketplaceService.getMarketplaceProductDetails(1L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Product not found", exception.getReason());
    }

    @Test
    void getMarketplaceVariantsDelegatesForActiveProduct() {
        ProductVariantResponse variant = new ProductVariantResponse(10L, 1L, "Red", "M",
                new BigDecimal("19.99"), 5, "url", LocalDateTime.now(), LocalDateTime.now());
        when(productService.getProductById(1L)).thenReturn(product(1L, "Tee", "19.99", 2L));
        when(productVariantService.getVariantsForProduct(1L)).thenReturn(List.of(variant));

        List<ProductVariantResponse> result = marketplaceService.getMarketplaceVariants(1L);

        assertEquals(1, result.size());
        assertEquals("Red", result.get(0).getColor());
    }

    @Test
    void getMarketplaceVariantsRejectsInactiveProduct() {
        ProductResponse inactive = product(1L, "Tee", "19.99", 2L);
        inactive.setActive(false);
        when(productService.getProductById(1L)).thenReturn(inactive);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> marketplaceService.getMarketplaceVariants(1L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(productVariantService, never()).getVariantsForProduct(1L);
    }

    @Test
    void getMarketplaceProductsByCategoryDelegates() {
        when(productService.getProductsByCategory(2L))
                .thenReturn(List.of(product(1L, "Tee", "19.99", 2L)));

        List<ProductResponse> result = marketplaceService.getMarketplaceProductsByCategory(2L);

        assertEquals(1, result.size());
    }

    @Test
    void searchMarketplaceProductsDelegates() {
        when(productService.searchProductsByName("tee"))
                .thenReturn(List.of(product(1L, "Classic Tee", "19.99", 2L)));

        List<ProductResponse> result = marketplaceService.searchMarketplaceProducts("tee");

        assertEquals(1, result.size());
    }

    @Test
    void getMarketplaceDesignsReturnsPublicDesigns() {
        when(designService.getPublicDesigns()).thenReturn(List.of(designResponse()));

        List<DesignResponse> result = marketplaceService.getMarketplaceDesigns(null);

        assertEquals(1, result.size());
        verify(designService).getPublicDesigns();
    }

    @Test
    void getMarketplaceDesignsForProductDelegates() {
        when(designService.getDesignsForProduct(1L)).thenReturn(List.of(designResponse()));

        List<DesignResponse> result = marketplaceService.getMarketplaceDesigns(1L);

        assertEquals(1, result.size());
        verify(designService).getDesignsForProduct(1L);
    }

    @Test
    void getTopProductsReturnsRankedProducts() {
        when(productVoteRepository.countVotesByActiveProduct()).thenReturn(List.of(
                row(2L, "Mug", 7),
                row(1L, "Tee", 3)
        ));

        List<VoteRankingResponse> result = marketplaceService.getTopProducts();

        assertEquals(2, result.size());
        assertEquals("PRODUCT", result.get(0).getTargetType());
        assertEquals(2L, result.get(0).getTargetId());
        assertEquals(7, result.get(0).getVoteCount());
    }

    @Test
    void getVotingRankingsMergesProductsAndDesignsSortedByVotes() {
        when(productVoteRepository.countVotesByActiveProduct()).thenReturn(List.of(
                row(1L, "Tee", 3),
                row(2L, "Mug", 5)
        ));
        when(productVoteRepository.countVotesByCommunityDesign()).thenReturn(List.of(
                row(9L, "Design D", 5)
        ));

        List<VoteRankingResponse> result = marketplaceService.getVotingRankings();

        assertEquals(3, result.size());
        assertEquals(2L, result.get(0).getTargetId());
        assertEquals(9L, result.get(1).getTargetId());
        assertEquals(1L, result.get(2).getTargetId());
        assertEquals("DESIGN", result.get(1).getTargetType());
    }

    @Test
    void getProductVotingSummaryReturnsCount() {
        when(productService.getProductById(1L)).thenReturn(product(1L, "Tee", "19.99", 2L));
        when(productVoteRepository.countByProductId(1L)).thenReturn(12L);

        VoteRankingResponse result = marketplaceService.getProductVotingSummary(1L);

        assertEquals("PRODUCT", result.getTargetType());
        assertEquals(1L, result.getTargetId());
        assertEquals("Tee", result.getTargetName());
        assertEquals(12, result.getVoteCount());
    }

    @Test
    void getProductVotingSummaryRejectsInactiveProduct() {
        ProductResponse inactive = product(1L, "Tee", "19.99", 2L);
        inactive.setActive(false);
        when(productService.getProductById(1L)).thenReturn(inactive);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> marketplaceService.getProductVotingSummary(1L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private ProductResponse product(Long id, String name, String price, Long categoryId) {
        return new ProductResponse(id, name, "Description", new BigDecimal(price), "https://img/url",
                true, true, categoryId, "T-Shirts", LocalDateTime.now(), LocalDateTime.now());
    }

    private DesignResponse designResponse() {
        return new DesignResponse(50L, "Cool Tee", "{\"objects\":[]}", "https://img/thumb",
                com.custommarket.backend.model.DesignVisibility.COMMUNITY, 8L, "alice", 1L,
                "Classic Tee", null, LocalDateTime.now(), LocalDateTime.now());
    }

    private ProductVoteRepository.TargetVoteCount row(Long id, String name, long voteCount) {
        return new ProductVoteRepository.TargetVoteCount() {
            @Override
            public Long getTargetId() {
                return id;
            }

            @Override
            public String getTargetName() {
                return name;
            }

            @Override
            public long getVoteCount() {
                return voteCount;
            }
        };
    }
}
