package com.custommarket.backend.service;

import com.custommarket.backend.dto.ProductVariantRequest;
import com.custommarket.backend.dto.ProductVariantResponse;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.ProductVariant;
import com.custommarket.backend.repository.ProductRepository;
import com.custommarket.backend.repository.ProductVariantRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductVariantServiceTest {

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductVariantService productVariantService;

    @Test
    void getVariantsRequiresExistingProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productVariantService.getVariantsForProduct(1L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Product not found", exception.getReason());
    }

    @Test
    void getVariantsForProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product()));
        when(productVariantRepository.findByProductId(1L)).thenReturn(List.of(variant()));

        List<ProductVariantResponse> responses = productVariantService.getVariantsForProduct(1L);

        assertEquals(1, responses.size());
        assertEquals("Black", responses.get(0).getColor());
        assertEquals("M", responses.get(0).getSize());
        assertEquals(1L, responses.get(0).getProductId());
    }

    @Test
    void createVariantRejectsNegativePrice() {
        ProductVariantRequest request = request();
        request.setPrice(new BigDecimal("-5.00"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productVariantService.createVariant(1L, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(productVariantRepository, never()).save(any());
    }

    @Test
    void createVariantRejectsNegativeStock() {
        ProductVariantRequest request = request();
        request.setStock(-1);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productVariantService.createVariant(1L, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(productVariantRepository, never()).save(any());
    }

    @Test
    void createVariantAssociatesWithProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product()));
        when(productVariantRepository.save(any(ProductVariant.class))).thenAnswer(invocation -> {
            ProductVariant variant = invocation.getArgument(0);
            variant.setId(20L);
            variant.setCreatedAt(LocalDateTime.now());
            variant.setUpdatedAt(LocalDateTime.now());
            return variant;
        });

        ProductVariantResponse response = productVariantService.createVariant(1L, request());

        assertEquals(20L, response.getId());
        assertEquals(1L, response.getProductId());
        assertEquals(new BigDecimal("24.99"), response.getPrice());
        assertEquals(12, response.getStock());
    }

    @Test
    void updateVariantThrowsWhenNotLinkedToProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product()));
        when(productVariantRepository.findByIdAndProductId(9L, 1L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productVariantService.updateVariant(1L, 9L, request())
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Product variant not found", exception.getReason());
    }

    @Test
    void updateVariantAppliesNewValues() {
        ProductVariant existing = variant();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product()));
        when(productVariantRepository.findByIdAndProductId(20L, 1L)).thenReturn(Optional.of(existing));
        when(productVariantRepository.save(any(ProductVariant.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductVariantRequest request = new ProductVariantRequest(
                "White",
                "L",
                new BigDecimal("29.99"),
                8,
                "https://img/white"
        );

        ProductVariantResponse response = productVariantService.updateVariant(1L, 20L, request);

        assertEquals("White", response.getColor());
        assertEquals("L", response.getSize());
        assertEquals(8, response.getStock());
    }

    private ProductVariantRequest request() {
        return new ProductVariantRequest("Black", "M", new BigDecimal("24.99"), 12, "https://img");
    }

    private Product product() {
        Product product = new Product();
        product.setId(1L);
        product.setName("Classic Tee");
        return product;
    }

    private ProductVariant variant() {
        ProductVariant variant = new ProductVariant();
        variant.setId(20L);
        variant.setColor("Black");
        variant.setSize("M");
        variant.setPrice(new BigDecimal("24.99"));
        variant.setStock(12);
        variant.setProduct(product());
        variant.setCreatedAt(LocalDateTime.now());
        variant.setUpdatedAt(LocalDateTime.now());
        return variant;
    }
}
