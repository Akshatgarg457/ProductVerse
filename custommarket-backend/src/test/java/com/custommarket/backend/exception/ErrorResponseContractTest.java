package com.custommarket.backend.exception;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.controller.CategoryController;
import com.custommarket.backend.dto.CategoryResponse;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Every error the API returns must carry the same {"message": ...} shape and nothing else,
 * because the React client parses it and the container's default /error body leaks the stack
 * trace and the raw exception message.
 */
@WebMvcTest(controllers = CategoryController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class ErrorResponseContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(roles = "USER")
    void unknownPathReturnsNotFoundWithoutStackTrace() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Not Found"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist())
                .andExpect(jsonPath("$.timestamp").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unsupportedMethodReturnsMethodNotAllowedWithoutStackTrace() throws Exception {
        mockMvc.perform(post("/api/categories/active"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Method Not Allowed"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());
    }

    @Test
    void nonNumericPathVariableReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/categories/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'id'"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void unexpectedFailureReturnsGenericMessageInsteadOfTheExceptionDetail() throws Exception {
        when(categoryService.getActiveCategories())
                .thenThrow(new IllegalStateException("connection refused to mysql://root:secret@db-host"));

        mockMvc.perform(get("/api/categories/active"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());
    }

    @Test
    void successfulResponseContractIsUnchanged() throws Exception {
        when(categoryService.getAllCategories()).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("T-Shirts"));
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
