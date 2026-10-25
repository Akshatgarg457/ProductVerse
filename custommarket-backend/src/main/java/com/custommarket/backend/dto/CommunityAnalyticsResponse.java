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
public class CommunityAnalyticsResponse {

    private long totalCommunityDesigns;
    private long totalLikes;
    private long totalComments;
    private long totalRemixes;
    private List<DesignEngagementResponse> mostLikedDesigns;
    private List<DesignEngagementResponse> mostRemixedDesigns;
    private List<DesignEngagementResponse> mostCommentedDesigns;
}
