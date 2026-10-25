package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.AnalyticsOverviewResponse;
import com.custommarket.backend.dto.CommunityAnalyticsResponse;
import com.custommarket.backend.dto.DesignEngagementResponse;
import com.custommarket.backend.dto.MarketplaceAnalyticsResponse;
import com.custommarket.backend.dto.ProductVoteCountResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.AdminAnalyticsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminAnalyticsController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class AdminAnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminAnalyticsService adminAnalyticsService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void communityAnalyticsWithoutAuthReturns401() throws Exception {
        mockMvc.perform(get("/api/admin/analytics/community"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void communityAnalyticsForbiddenForRegularUser() throws Exception {
        mockMvc.perform(get("/api/admin/analytics/community"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void communityAnalyticsReturnsTotalsAndRankingsForAdmin() throws Exception {
        when(adminAnalyticsService.getCommunityAnalytics()).thenReturn(new CommunityAnalyticsResponse(
                7L, 25L, 40L, 9L,
                List.of(new DesignEngagementResponse(1L, "Sunset Tee", 11L, "john", 12L, 0L, 4L)),
                List.of(),
                List.of()));

        mockMvc.perform(get("/api/admin/analytics/community"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCommunityDesigns").value(7))
                .andExpect(jsonPath("$.totalLikes").value(25))
                .andExpect(jsonPath("$.totalComments").value(40))
                .andExpect(jsonPath("$.totalRemixes").value(9))
                .andExpect(jsonPath("$.mostLikedDesigns[0].designId").value(1))
                .andExpect(jsonPath("$.mostLikedDesigns[0].designName").value("Sunset Tee"))
                .andExpect(jsonPath("$.mostLikedDesigns[0].creatorId").value(11))
                .andExpect(jsonPath("$.mostLikedDesigns[0].creatorUsername").value("john"))
                .andExpect(jsonPath("$.mostLikedDesigns[0].likeCount").value(12))
                .andExpect(jsonPath("$.mostLikedDesigns[0].remixCount").value(4))
                .andExpect(jsonPath("$.mostRemixedDesigns.length()").value(0))
                .andExpect(jsonPath("$.mostCommentedDesigns.length()").value(0));
    }

    @Test
    void marketplaceAnalyticsWithoutAuthReturns401() throws Exception {
        mockMvc.perform(get("/api/admin/analytics/marketplace"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void marketplaceAnalyticsForbiddenForRegularUser() throws Exception {
        mockMvc.perform(get("/api/admin/analytics/marketplace"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void marketplaceAnalyticsReturnsTotalsAndRankingsForAdmin() throws Exception {
        when(adminAnalyticsService.getMarketplaceAnalytics()).thenReturn(new MarketplaceAnalyticsResponse(
                15L, 50L, 42L, 8L,
                List.of(new ProductVoteCountResponse(1L, "Classic Tee", 20L)),
                List.of(new ProductVoteCountResponse(1L, "Classic Tee", 20L)),
                List.of()));

        mockMvc.perform(get("/api/admin/analytics/marketplace"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").value(15))
                .andExpect(jsonPath("$.totalVotes").value(50))
                .andExpect(jsonPath("$.productVotes").value(42))
                .andExpect(jsonPath("$.designVotes").value(8))
                .andExpect(jsonPath("$.mostVotedProducts[0].productId").value(1))
                .andExpect(jsonPath("$.mostVotedProducts[0].productName").value("Classic Tee"))
                .andExpect(jsonPath("$.mostVotedProducts[0].voteCount").value(20))
                .andExpect(jsonPath("$.productVoteCounts.length()").value(1))
                .andExpect(jsonPath("$.popularCategories.length()").value(0));
    }

    @Test
    void engagementOverviewWithoutAuthReturns401() throws Exception {
        mockMvc.perform(get("/api/admin/analytics/overview"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void engagementOverviewForbiddenForRegularUser() throws Exception {
        mockMvc.perform(get("/api/admin/analytics/overview"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void engagementOverviewReturnsTotalsForAdmin() throws Exception {
        when(adminAnalyticsService.getEngagementOverview()).thenReturn(new AnalyticsOverviewResponse(
                10L, 6L, 4L, 20L, 5L, 45L,
                List.of(new DesignEngagementResponse(3L, "Retro Mug", 13L, "alice", 0L, 0L, 10L)),
                List.of(new ProductVoteCountResponse(2L, "Canvas Bag", 9L))));

        mockMvc.perform(get("/api/admin/analytics/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLikes").value(10))
                .andExpect(jsonPath("$.totalComments").value(6))
                .andExpect(jsonPath("$.totalRemixes").value(4))
                .andExpect(jsonPath("$.productVotes").value(20))
                .andExpect(jsonPath("$.designVotes").value(5))
                .andExpect(jsonPath("$.totalEngagement").value(45))
                .andExpect(jsonPath("$.mostEngagedDesigns[0].designId").value(3))
                .andExpect(jsonPath("$.mostEngagedDesigns[0].remixCount").value(10))
                .andExpect(jsonPath("$.mostPopularProducts[0].productId").value(2))
                .andExpect(jsonPath("$.mostPopularProducts[0].voteCount").value(9));
    }
}
