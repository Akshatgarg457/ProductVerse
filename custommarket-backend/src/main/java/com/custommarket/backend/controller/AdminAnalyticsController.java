package com.custommarket.backend.controller;

import com.custommarket.backend.dto.AnalyticsOverviewResponse;
import com.custommarket.backend.dto.CommunityAnalyticsResponse;
import com.custommarket.backend.dto.MarketplaceAnalyticsResponse;
import com.custommarket.backend.service.AdminAnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/analytics")
@RequiredArgsConstructor
public class AdminAnalyticsController {

    private final AdminAnalyticsService adminAnalyticsService;

    @GetMapping("/community")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CommunityAnalyticsResponse> getCommunityAnalytics() {
        return ResponseEntity.ok(adminAnalyticsService.getCommunityAnalytics());
    }

    @GetMapping("/marketplace")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MarketplaceAnalyticsResponse> getMarketplaceAnalytics() {
        return ResponseEntity.ok(adminAnalyticsService.getMarketplaceAnalytics());
    }

    @GetMapping("/overview")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AnalyticsOverviewResponse> getEngagementOverview() {
        return ResponseEntity.ok(adminAnalyticsService.getEngagementOverview());
    }
}
