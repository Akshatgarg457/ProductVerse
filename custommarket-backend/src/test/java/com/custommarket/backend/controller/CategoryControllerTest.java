package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.CategoryRequest;
import com.custommarket.backend.dto.CategoryResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.CategoryService;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CategoryController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void getActiveCategoriesIsPublic() throws Exception {
        when(categoryService.getActiveCategories()).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/categories/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("T-Shirts"));
    }

    @Test
    void getAllCategoriesIsPublic() throws Exception {
        when(categoryService.getAllCategories()).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void getCategoryByIdIsPublic() throws Exception {
        when(categoryService.getCategoryById(1L)).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/categories/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("T-Shirts"));
    }

    @Test
    void getCategoryByIdReturnsNotFound() throws Exception {
        when(categoryService.getCategoryById(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));

        mockMvc.perform(get("/api/categories/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Category not found"));
    }

    @Test
    void createCategoryWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T-Shirts\"}"))
                .andExpect(status().isUnauthorized());

        verify(categoryService, never()).createCategory(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void createCategoryAsUserReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T-Shirts\"}"))
                .andExpect(status().isForbidden());

        verify(categoryService, never()).createCategory(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategoryAsAdminReturnsCreated() throws Exception {
        when(categoryService.createCategory(any(CategoryRequest.class))).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T-Shirts\",\"description\":\"Printed tees\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategoryRejectsBlankName() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").value("Category name is required"));

        verify(categoryService, never()).createCategory(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategoryReturnsConflictForDuplicateName() throws Exception {
        when(categoryService.createCategory(any(CategoryRequest.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists"));

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T-Shirts\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Category already exists"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateCategoryAsUserReturnsForbidden() throws Exception {
        mockMvc.perform(put("/api/categories/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hoodies\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateCategoryAsAdminReturnsOk() throws Exception {
        when(categoryService.updateCategory(eq(1L), any(CategoryRequest.class))).thenReturn(sampleResponse());

        mockMvc.perform(put("/api/categories/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T-Shirts\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("T-Shirts"));
    }

    @Test
    void deactivateCategoryWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/categories/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deactivateCategoryAsAdminReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/categories/1"))
                .andExpect(status().isNoContent());

        verify(categoryService).deactivateCategory(1L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deactivateCategoryReturnsNotFound() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"))
                .when(categoryService).deactivateCategory(99L);

        mockMvc.perform(delete("/api/categories/99"))
                .andExpect(status().isNotFound());
    }

    private CategoryResponse sampleResponse() {
        return new CategoryResponse(
                1L,
                "T-Shirts",
                "Printed tees",
                null,
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }
}
