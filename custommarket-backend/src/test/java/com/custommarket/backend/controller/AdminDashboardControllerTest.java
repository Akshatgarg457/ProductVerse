package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.AdminDashboardResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.AdminDashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminDashboardController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class AdminDashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminDashboardService adminDashboardService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void dashboardSummaryWithoutAuthReturns401() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard/summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void dashboardSummaryForbiddenForRegularUser() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard/summary"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void dashboardSummaryReturnsAggregatesForAdmin() throws Exception {
        when(adminDashboardService.getDashboardSummary()).thenReturn(new AdminDashboardResponse(
                12L, 8L, 4L, 15L, 6L,
                3L, 2L, 1L, 0L, 0L, 0L,
                new BigDecimal("239.94"),
                List.of()));

        mockMvc.perform(get("/api/admin/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(12))
                .andExpect(jsonPath("$.totalProducts").value(8))
                .andExpect(jsonPath("$.totalCategories").value(4))
                .andExpect(jsonPath("$.totalDesigns").value(15))
                .andExpect(jsonPath("$.totalOrders").value(6))
                .andExpect(jsonPath("$.pendingOrders").value(3))
                .andExpect(jsonPath("$.confirmedOrders").value(2))
                .andExpect(jsonPath("$.totalPaidAmount").value(239.94))
                .andExpect(jsonPath("$.recentOrders.length()").value(0));
    }
}
