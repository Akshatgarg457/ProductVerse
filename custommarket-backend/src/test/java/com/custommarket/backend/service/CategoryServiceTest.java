package com.custommarket.backend.service;

import com.custommarket.backend.dto.CategoryRequest;
import com.custommarket.backend.dto.CategoryResponse;
import com.custommarket.backend.model.Category;
import com.custommarket.backend.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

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
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void getAllCategoriesMapsEntitiesToResponses() {
        when(categoryRepository.findAll()).thenReturn(List.of(category(1L, "T-Shirts", true)));

        List<CategoryResponse> responses = categoryService.getAllCategories();

        assertEquals(1, responses.size());
        assertEquals("T-Shirts", responses.get(0).getName());
        assertEquals(1L, responses.get(0).getId());
    }

    @Test
    void getActiveCategoriesReturnsOnlyActiveRows() {
        when(categoryRepository.findByActiveTrue()).thenReturn(List.of(category(2L, "Hoodies", true)));

        List<CategoryResponse> responses = categoryService.getActiveCategories();

        assertEquals(1, responses.size());
        assertTrue(responses.get(0).getActive());
        assertEquals("Hoodies", responses.get(0).getName());
    }

    @Test
    void getCategoryByIdThrowsNotFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> categoryService.getCategoryById(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Category not found", exception.getReason());
    }

    @Test
    void createCategoryRejectsDuplicateNameIgnoringCase() {
        CategoryRequest request = new CategoryRequest("t-shirts", "Printed tees", null, true);
        when(categoryRepository.existsByNameIgnoreCase("t-shirts")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> categoryService.createCategory(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void createCategoryTrimsNameAndDefaultsActiveToTrue() {
        CategoryRequest request = new CategoryRequest("  Watches  ", "Timepieces", "https://img", null);
        when(categoryRepository.existsByNameIgnoreCase("Watches")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category category = invocation.getArgument(0);
            category.setId(5L);
            category.setCreatedAt(LocalDateTime.now());
            category.setUpdatedAt(LocalDateTime.now());
            return category;
        });

        CategoryResponse response = categoryService.createCategory(request);

        assertEquals(5L, response.getId());
        assertEquals("Watches", response.getName());
        assertTrue(response.getActive());
    }

    @Test
    void updateCategoryRejectsDuplicateNameOnAnotherRecord() {
        Category existing = category(1L, "T-Shirts", true);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Hoodies", 1L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> categoryService.updateCategory(1L, new CategoryRequest("Hoodies", "Updated", null, true))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void updateCategoryThrowsNotFound() {
        when(categoryRepository.findById(8L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> categoryService.updateCategory(8L, new CategoryRequest("Hats", null, null, true))
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void deactivateCategorySetsActiveFalseWithoutDeleting() {
        Category existing = category(3L, "Watches", true);
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        categoryService.deactivateCategory(3L);

        assertFalse(existing.getActive());
        verify(categoryRepository).save(existing);
        verify(categoryRepository, never()).delete(any());
        verify(categoryRepository, never()).deleteById(any());
    }

    @Test
    void deactivateCategoryThrowsNotFound() {
        when(categoryRepository.findById(4L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> categoryService.deactivateCategory(4L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private Category category(Long id, String name, boolean active) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        category.setActive(active);
        category.setCreatedAt(LocalDateTime.now());
        category.setUpdatedAt(LocalDateTime.now());
        return category;
    }
}
