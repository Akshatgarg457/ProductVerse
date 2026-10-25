package com.custommarket.backend.controller;

import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.ProductResponse;
import com.custommarket.backend.dto.ProductVariantResponse;
import com.custommarket.backend.dto.VoteRankingResponse;
import com.custommarket.backend.service.MarketplaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/marketplace")
@RequiredArgsConstructor
public class MarketplaceController {

    private final MarketplaceService marketplaceService;

    @GetMapping("/products")
    public ResponseEntity<List<ProductResponse>> getMarketplaceProducts(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String sort
    ) {
        return ResponseEntity.ok(marketplaceService.getMarketplaceProducts(
                categoryId, search, minPrice, maxPrice, sort));
    }

    @GetMapping("/products/search")
    public ResponseEntity<List<ProductResponse>> searchMarketplaceProducts(@RequestParam String name) {
        return ResponseEntity.ok(marketplaceService.searchMarketplaceProducts(name));
    }

    @GetMapping("/products/top")
    public ResponseEntity<List<VoteRankingResponse>> getTopProducts() {
        return ResponseEntity.ok(marketplaceService.getTopProducts());
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ProductResponse> getMarketplaceProductDetails(@PathVariable Long id) {
        return ResponseEntity.ok(marketplaceService.getMarketplaceProductDetails(id));
    }

    @GetMapping("/products/{id}/variants")
    public ResponseEntity<List<ProductVariantResponse>> getMarketplaceVariants(@PathVariable Long id) {
        return ResponseEntity.ok(marketplaceService.getMarketplaceVariants(id));
    }

    @GetMapping("/categories/{categoryId}/products")
    public ResponseEntity<List<ProductResponse>> getMarketplaceProductsByCategory(
            @PathVariable Long categoryId) {
        return ResponseEntity.ok(marketplaceService.getMarketplaceProductsByCategory(categoryId));
    }

    @GetMapping("/designs")
    public ResponseEntity<List<DesignResponse>> getMarketplaceDesigns(
            @RequestParam(required = false) Long productId) {
        return ResponseEntity.ok(marketplaceService.getMarketplaceDesigns(productId));
    }

    @GetMapping("/voting")
    public ResponseEntity<List<VoteRankingResponse>> getVotingRankings() {
        return ResponseEntity.ok(marketplaceService.getVotingRankings());
    }

    @GetMapping("/voting/{productId}")
    public ResponseEntity<VoteRankingResponse> getProductVotingSummary(@PathVariable Long productId) {
        return ResponseEntity.ok(marketplaceService.getProductVotingSummary(productId));
    }
}
