package com.custommarket.backend.service;

import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.ProductResponse;
import com.custommarket.backend.dto.ProductVariantResponse;
import com.custommarket.backend.dto.VoteRankingResponse;
import com.custommarket.backend.repository.CategoryRepository;
import com.custommarket.backend.repository.ProductVoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MarketplaceService {

    public static final String SORT_PRICE_ASC = "price_asc";
    public static final String SORT_PRICE_DESC = "price_desc";
    public static final String SORT_NAME_ASC = "name_asc";
    public static final String SORT_NAME_DESC = "name_desc";

    private static final String TARGET_TYPE_PRODUCT = "PRODUCT";
    private static final String TARGET_TYPE_DESIGN = "DESIGN";

    private final ProductService productService;
    private final ProductVariantService productVariantService;
    private final DesignService designService;
    private final CategoryRepository categoryRepository;
    private final ProductVoteRepository productVoteRepository;

    @Transactional(readOnly = true)
    public List<ProductResponse> getMarketplaceProducts(Long categoryId, String search,
                                                        BigDecimal minPrice, BigDecimal maxPrice,
                                                        String sort) {
        validatePriceFilters(minPrice, maxPrice);
        Comparator<ProductResponse> comparator = parseSort(sort);

        if (categoryId != null && !categoryRepository.existsById(categoryId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found");
        }

        return productService.getActiveProducts()
                .stream()
                .filter(product -> categoryId == null
                        || categoryId.equals(product.getCategoryId()))
                .filter(product -> search == null || search.isBlank()
                        || product.getName().toLowerCase().contains(search.trim().toLowerCase()))
                .filter(product -> minPrice == null
                        || product.getBasePrice().compareTo(minPrice) >= 0)
                .filter(product -> maxPrice == null
                        || product.getBasePrice().compareTo(maxPrice) <= 0)
                .sorted(comparator)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getMarketplaceProductDetails(Long productId) {
        ProductResponse product = productService.getProductById(productId);
        assertActive(product);
        return product;
    }

    @Transactional(readOnly = true)
    public List<ProductVariantResponse> getMarketplaceVariants(Long productId) {
        assertActive(productService.getProductById(productId));
        return productVariantService.getVariantsForProduct(productId);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getMarketplaceProductsByCategory(Long categoryId) {
        return productService.getProductsByCategory(categoryId);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchMarketplaceProducts(String name) {
        return productService.searchProductsByName(name);
    }

    @Transactional(readOnly = true)
    public List<DesignResponse> getMarketplaceDesigns(Long productId) {
        if (productId == null) {
            return designService.getPublicDesigns();
        }
        return designService.getDesignsForProduct(productId);
    }

    @Transactional(readOnly = true)
    public List<VoteRankingResponse> getTopProducts() {
        return productVoteRepository.countVotesByActiveProduct()
                .stream()
                .map(row -> new VoteRankingResponse(TARGET_TYPE_PRODUCT, row.getTargetId(),
                        row.getTargetName(), row.getVoteCount()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VoteRankingResponse> getVotingRankings() {
        List<VoteRankingResponse> rankings = new ArrayList<>();
        productVoteRepository.countVotesByActiveProduct()
                .forEach(row -> rankings.add(new VoteRankingResponse(TARGET_TYPE_PRODUCT,
                        row.getTargetId(), row.getTargetName(), row.getVoteCount())));
        productVoteRepository.countVotesByCommunityDesign()
                .forEach(row -> rankings.add(new VoteRankingResponse(TARGET_TYPE_DESIGN,
                        row.getTargetId(), row.getTargetName(), row.getVoteCount())));

        rankings.sort(Comparator.comparingLong(VoteRankingResponse::getVoteCount).reversed()
                .thenComparing(VoteRankingResponse::getTargetId));
        return rankings;
    }

    @Transactional(readOnly = true)
    public VoteRankingResponse getProductVotingSummary(Long productId) {
        ProductResponse product = productService.getProductById(productId);
        assertActive(product);
        long voteCount = productVoteRepository.countByProductId(productId);
        return new VoteRankingResponse(TARGET_TYPE_PRODUCT, productId, product.getName(), voteCount);
    }

    private void assertActive(ProductResponse product) {
        if (Boolean.FALSE.equals(product.getActive())) {
            // Inactive products are not part of the marketplace
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }
    }

    private void validatePriceFilters(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum price cannot be negative");
        }
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maximum price cannot be negative");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Minimum price cannot be greater than maximum price");
        }
    }

    private Comparator<ProductResponse> parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Comparator.comparing(ProductResponse::getId);
        }

        return switch (sort) {
            case SORT_PRICE_ASC -> Comparator.comparing(ProductResponse::getBasePrice);
            case SORT_PRICE_DESC -> Comparator.comparing(ProductResponse::getBasePrice).reversed();
            case SORT_NAME_ASC -> Comparator.comparing(ProductResponse::getName, String.CASE_INSENSITIVE_ORDER);
            case SORT_NAME_DESC -> Comparator.comparing(ProductResponse::getName, String.CASE_INSENSITIVE_ORDER)
                    .reversed();
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid sort option. Allowed values: "
                            + SORT_PRICE_ASC + ", " + SORT_PRICE_DESC + ", "
                            + SORT_NAME_ASC + ", " + SORT_NAME_DESC);
        };
    }
}
