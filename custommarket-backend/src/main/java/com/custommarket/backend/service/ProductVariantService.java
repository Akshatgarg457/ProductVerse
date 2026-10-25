package com.custommarket.backend.service;

import com.custommarket.backend.dto.ProductVariantRequest;
import com.custommarket.backend.dto.ProductVariantResponse;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.ProductVariant;
import com.custommarket.backend.repository.ProductRepository;
import com.custommarket.backend.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductVariantService {

    private final ProductVariantRepository productVariantRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<ProductVariantResponse> getVariantsForProduct(Long productId) {
        findProduct(productId);
        return productVariantRepository.findByProductId(productId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProductVariantResponse createVariant(Long productId, ProductVariantRequest request) {
        validateVariantValues(request);
        Product product = findProduct(productId);

        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        applyRequest(variant, request);

        return toResponse(productVariantRepository.save(variant));
    }

    @Transactional
    public ProductVariantResponse updateVariant(Long productId, Long variantId, ProductVariantRequest request) {
        validateVariantValues(request);
        findProduct(productId);

        ProductVariant variant = productVariantRepository.findByIdAndProductId(variantId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product variant not found"));

        applyRequest(variant, request);
        return toResponse(productVariantRepository.save(variant));
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private void applyRequest(ProductVariant variant, ProductVariantRequest request) {
        variant.setColor(request.getColor());
        variant.setSize(request.getSize());
        variant.setPrice(request.getPrice());
        variant.setStock(request.getStock());
        variant.setImageUrl(request.getImageUrl());
    }

    private void validateVariantValues(ProductVariantRequest request) {
        if (request.getPrice() != null && request.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Price cannot be negative");
        }
        if (request.getStock() != null && request.getStock() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stock cannot be negative");
        }
    }

    private ProductVariantResponse toResponse(ProductVariant variant) {
        return new ProductVariantResponse(
                variant.getId(),
                variant.getProduct() != null ? variant.getProduct().getId() : null,
                variant.getColor(),
                variant.getSize(),
                variant.getPrice(),
                variant.getStock(),
                variant.getImageUrl(),
                variant.getCreatedAt(),
                variant.getUpdatedAt()
        );
    }
}
