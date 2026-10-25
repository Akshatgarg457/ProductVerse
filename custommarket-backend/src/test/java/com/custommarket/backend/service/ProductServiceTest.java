package com.custommarket.backend.service;

import com.custommarket.backend.dto.ProductRequest;
import com.custommarket.backend.dto.ProductResponse;
import com.custommarket.backend.model.Category;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.repository.CategoryRepository;
import com.custommarket.backend.repository.ProductRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void getActiveProductsMapsEntities() {
        when(productRepository.findByActiveTrue()).thenReturn(List.of(product()));

        List<ProductResponse> responses = productService.getActiveProducts();

        assertEquals(1, responses.size());
        assertEquals("Classic Tee", responses.get(0).getName());
        assertEquals(10L, responses.get(0).getCategoryId());
    }

    @Test
    void getProductByIdThrowsNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productService.getProductById(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Product not found", exception.getReason());
    }

    @Test
    void getProductsByCategoryThrowsWhenCategoryMissing() {
        when(categoryRepository.existsById(8L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productService.getProductsByCategory(8L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(productRepository, never()).findByCategoryIdAndActiveTrue(any());
    }

    @Test
    void searchRejectsBlankName() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productService.searchProductsByName("  ")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void searchActiveProductsByName() {
        when(productRepository.findByActiveTrueAndNameContainingIgnoreCase("tee"))
                .thenReturn(List.of(product()));

        List<ProductResponse> responses = productService.searchProductsByName(" tee ");

        assertEquals(1, responses.size());
        assertEquals("Classic Tee", responses.get(0).getName());
    }

    @Test
    void createProductRejectsMissingCategory() {
        ProductRequest request = request();
        when(categoryRepository.findById(10L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productService.createProduct(request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(productRepository, never()).save(any());
    }

    @Test
    void createProductRejectsInactiveCategory() {
        Category category = category();
        category.setActive(false);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productService.createProduct(request())
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Category is not active", exception.getReason());
    }

    @Test
    void createProductRejectsNegativePrice() {
        ProductRequest request = request();
        request.setBasePrice(new BigDecimal("-1.00"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productService.createProduct(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(productRepository, never()).save(any());
    }

    @Test
    void createProductDefaultsActiveAndCustomizable() {
        ProductRequest request = request();
        request.setActive(null);
        request.setCustomizable(null);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category()));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(1L);
            product.setCreatedAt(LocalDateTime.now());
            product.setUpdatedAt(LocalDateTime.now());
            return product;
        });

        ProductResponse response = productService.createProduct(request);

        assertEquals("Classic Tee", response.getName());
        assertTrue(response.getActive());
        assertTrue(response.getCustomizable());
        assertEquals(10L, response.getCategoryId());
    }

    @Test
    void updateProductThrowsNotFound() {
        when(productRepository.findById(5L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productService.updateProduct(5L, request())
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void deactivateProductSetsActiveFalse() {
        Product existing = product();
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        productService.deactivateProduct(1L);

        assertFalse(existing.getActive());
        verify(productRepository).save(existing);
        verify(productRepository, never()).delete(any());
    }

    private ProductRequest request() {
        return new ProductRequest(
                "Classic Tee",
                "Cotton t-shirt",
                new BigDecimal("19.99"),
                "https://img",
                true,
                true,
                10L
        );
    }

    private Product product() {
        Product product = new Product();
        product.setId(1L);
        product.setName("Classic Tee");
        product.setDescription("Cotton t-shirt");
        product.setBasePrice(new BigDecimal("19.99"));
        product.setActive(true);
        product.setCustomizable(true);
        product.setCategory(category());
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());
        return product;
    }

    private Category category() {
        Category category = new Category();
        category.setId(10L);
        category.setName("T-Shirts");
        category.setActive(true);
        return category;
    }
}
