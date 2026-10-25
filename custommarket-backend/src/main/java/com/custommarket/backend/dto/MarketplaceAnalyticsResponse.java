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
public class MarketplaceAnalyticsResponse {

    private long totalProducts;
    private long totalVotes;
    private long productVotes;
    private long designVotes;
    private List<ProductVoteCountResponse> mostVotedProducts;
    private List<ProductVoteCountResponse> productVoteCounts;
    private List<CategoryVoteCountResponse> popularCategories;
}
