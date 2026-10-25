package com.custommarket.backend.service;

import com.custommarket.backend.dto.ProductRequest;
import com.custommarket.backend.dto.ProductResponse;
import com.custommarket.backend.model.Category;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.repository.CategoryRepository;
import com.custommarket.backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<ProductResponse> getActiveProducts() {
        return productRepository.findByActiveTrue()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        return toResponse(findProduct(id));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByCategory(Long categoryId) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found");
        }

        return productRepository.findByCategoryIdAndActiveTrue(categoryId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchProductsByName(String name) {
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search name is required");
        }

        return productRepository.findByActiveTrueAndNameContainingIgnoreCase(name.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        validatePrice(request.getBasePrice(), "Base price cannot be negative");
        Category category = findUsableCategory(request.getCategoryId());

        Product product = new Product();
        applyRequest(product, request, category);
        product.setActive(request.getActive() != null ? request.getActive() : true);
        product.setCustomizable(request.getCustomizable() != null ? request.getCustomizable() : true);

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        validatePrice(request.getBasePrice(), "Base price cannot be negative");
        Product product = findProduct(id);
        Category category = findUsableCategory(request.getCategoryId());

        applyRequest(product, request, category);
        if (request.getActive() != null) {
            product.setActive(request.getActive());
        }
        if (request.getCustomizable() != null) {
            product.setCustomizable(request.getCustomizable());
        }

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void deactivateProduct(Long id) {
        Product product = findProduct(id);
        product.setActive(false);
        productRepository.save(product);
    }

    private void applyRequest(Product product, ProductRequest request, Category category) {
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription());
        product.setBasePrice(request.getBasePrice());
        product.setImageUrl(request.getImageUrl());
        product.setCategory(category);
    }

    private Category findUsableCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));

        if (Boolean.FALSE.equals(category.getActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category is not active");
        }

        return category;
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private void validatePrice(BigDecimal price, String message) {
        if (price != null && price.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private ProductResponse toResponse(Product product) {
        Category category = product.getCategory();
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getBasePrice(),
                product.getImageUrl(),
                product.getCustomizable(),
                product.getActive(),
                category != null ? category.getId() : null,
                category != null ? category.getName() : null,
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
