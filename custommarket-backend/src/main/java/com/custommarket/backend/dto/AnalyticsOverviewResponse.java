package com.custommarket.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsOverviewResponse {

    private long totalLikes;
    private long totalComments;
    private long totalRemixes;
    private long productVotes;
    private long designVotes;
    private long totalEngagement;
    private List<DesignEngagementResponse> mostEngagedDesigns;
    private List<ProductVoteCountResponse> mostPopularProducts;
}
