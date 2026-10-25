package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = CategoryController.class,
        properties = "cors.allowed-origins=http://localhost:5173,https://shop.example.com"
)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class CorsControllerTest {

    private static final String DEV_ORIGIN = "http://localhost:5173";
    private static final String UNAPPROVED_ORIGIN = "http://evil.example.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void preflightFromAllowedOriginIsAcceptedWithoutAuthentication() throws Exception {
        mockMvc.perform(options("/api/categories")
                        .header(HttpHeaders.ORIGIN, DEV_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, DEV_ORIGIN))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, allOf(
                        containsString("GET"),
                        containsString("POST"),
                        containsString("PUT"),
                        containsString("PATCH"),
                        containsString("DELETE"),
                        containsString("OPTIONS"))))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, allOf(
                        containsStringIgnoringCase("authorization"),
                        containsStringIgnoringCase("content-type"))))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));

        verify(categoryService, never()).createCategory(any());
    }

    @Test
    void preflightFromEveryConfiguredOriginIsAllowed() throws Exception {
        mockMvc.perform(options("/api/categories")
                        .header(HttpHeaders.ORIGIN, "https://shop.example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://shop.example.com"));
    }

    @Test
    void preflightFromUnapprovedOriginIsRejected() throws Exception {
        mockMvc.perform(options("/api/categories")
                        .header(HttpHeaders.ORIGIN, UNAPPROVED_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void crossOriginResponseDoesNotAllowCredentials() throws Exception {
        when(categoryService.getAllCategories()).thenReturn(List.of(sampleCategory()));

        mockMvc.perform(get("/api/categories").header(HttpHeaders.ORIGIN, DEV_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, DEV_ORIGIN))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS))
                .andExpect(jsonPath("$[0].name").value("T-Shirts"));
    }

    @Test
    void browserRequestWithBearerTokenIsAuthenticated() throws Exception {
        when(categoryService.getAllCategories()).thenReturn(List.of(sampleCategory()));
        givenValidToken("browser-jwt", "ROLE_USER");

        mockMvc.perform(get("/api/categories")
                        .header(HttpHeaders.ORIGIN, DEV_ORIGIN)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer browser-jwt"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, DEV_ORIGIN))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void browserRequestWithAdminTokenCanReachAdminEndpoint() throws Exception {
        when(categoryService.createCategory(any())).thenReturn(sampleCategory());
        givenValidToken("admin-jwt", "ROLE_ADMIN");

        mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.ORIGIN, DEV_ORIGIN)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T-Shirts\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, DEV_ORIGIN));
    }

    @Test
    void browserRequestWithUserTokenIsForbiddenOnAdminEndpointWithoutStackTrace() throws Exception {
        givenValidToken("browser-jwt", "ROLE_USER");

        mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.ORIGIN, DEV_ORIGIN)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer browser-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T-Shirts\"}"))
                .andExpect(status().isForbidden())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, DEV_ORIGIN))
                .andExpect(jsonPath("$.message").value("Forbidden"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());

        verify(categoryService, never()).createCategory(any());
    }

    @Test
    void unauthenticatedBrowserRequestReturns401WithoutStackTrace() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.ORIGIN, DEV_ORIGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T-Shirts\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, DEV_ORIGIN))
                .andExpect(jsonPath("$.message").value("Unauthorized"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());

        verify(categoryService, never()).createCategory(any());
    }

    private void givenValidToken(String token, String role) {
        UserDetails userDetails = User.withUsername("john")
                .password("encoded-password")
                .authorities(role)
                .build();
        when(jwtService.extractUsername(token)).thenReturn("john");
        when(customUserDetailsService.loadUserByUsername("john")).thenReturn(userDetails);
        when(jwtService.isTokenValid(token, userDetails)).thenReturn(true);
    }

    private CategoryResponse sampleCategory() {
        return new CategoryResponse(
                1L, "T-Shirts", "Printed tees", null, true,
                LocalDateTime.now(), LocalDateTime.now());
    }
}
