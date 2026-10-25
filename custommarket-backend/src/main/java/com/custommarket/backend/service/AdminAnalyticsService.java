package com.custommarket.backend.service;

import com.custommarket.backend.dto.AnalyticsOverviewResponse;
import com.custommarket.backend.dto.CategoryVoteCountResponse;
import com.custommarket.backend.dto.CommunityAnalyticsResponse;
import com.custommarket.backend.dto.DesignEngagementResponse;
import com.custommarket.backend.dto.MarketplaceAnalyticsResponse;
import com.custommarket.backend.dto.ProductVoteCountResponse;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.repository.CommentRepository;
import com.custommarket.backend.repository.DesignRepository;
import com.custommarket.backend.repository.LikeRepository;
import com.custommarket.backend.repository.ProductRepository;
import com.custommarket.backend.repository.ProductVoteRepository;
import com.custommarket.backend.repository.RemixRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToLongFunction;

@Service
@RequiredArgsConstructor
public class AdminAnalyticsService {

    static final int TOP_RESULT_LIMIT = 5;

    private final DesignRepository designRepository;
    private final LikeRepository likeRepository;
    private final CommentRepository commentRepository;
    private final RemixRepository remixRepository;
    private final ProductRepository productRepository;
    private final ProductVoteRepository productVoteRepository;

    @Transactional(readOnly = true)
    public CommunityAnalyticsResponse getCommunityAnalytics() {
        List<DesignEngagementResponse> engagement = mergeDesignEngagement();
        return new CommunityAnalyticsResponse(
                designRepository.countByVisibility(DesignVisibility.COMMUNITY),
                likeRepository.countLikesOnCommunityDesigns(),
                commentRepository.countCommentsOnCommunityDesigns(),
                remixRepository.countRemixesOfCommunityDesigns(),
                topBy(engagement, DesignEngagementResponse::getLikeCount),
                topBy(engagement, DesignEngagementResponse::getRemixCount),
                topBy(engagement, DesignEngagementResponse::getCommentCount));
    }

    @Transactional(readOnly = true)
    public MarketplaceAnalyticsResponse getMarketplaceAnalytics() {
        List<ProductVoteCountResponse> productVoteCounts = productVoteRepository.countVotesByActiveProduct()
                .stream()
                .map(row -> new ProductVoteCountResponse(
                        row.getTargetId(), row.getTargetName(), row.getVoteCount()))
                .toList();

        return new MarketplaceAnalyticsResponse(
                productRepository.count(),
                productVoteRepository.count(),
                productVoteRepository.countByProductIdNotNull(),
                productVoteRepository.countByDesignIdNotNull(),
                productVoteCounts.stream().limit(TOP_RESULT_LIMIT).toList(),
                productVoteCounts,
                productVoteRepository.countVotesByActiveProductCategory()
                        .stream()
                        .map(row -> new CategoryVoteCountResponse(
                                row.getCategoryId(), row.getCategoryName(), row.getVoteCount()))
                        .toList());
    }

    @Transactional(readOnly = true)
    public AnalyticsOverviewResponse getEngagementOverview() {
        List<DesignEngagementResponse> engagement = mergeDesignEngagement();
        long totalLikes = likeRepository.countLikesOnCommunityDesigns();
        long totalComments = commentRepository.countCommentsOnCommunityDesigns();
        long totalRemixes = remixRepository.countRemixesOfCommunityDesigns();
        long productVotes = productVoteRepository.countByProductIdNotNull();
        long designVotes = productVoteRepository.countByDesignIdNotNull();

        return new AnalyticsOverviewResponse(
                totalLikes,
                totalComments,
                totalRemixes,
                productVotes,
                designVotes,
                totalLikes + totalComments + totalRemixes + productVotes + designVotes,
                topBy(engagement, row ->
                        row.getLikeCount() + row.getCommentCount() + row.getRemixCount()),
                productVoteRepository.countVotesByActiveProduct()
                        .stream()
                        .map(row -> new ProductVoteCountResponse(
                                row.getTargetId(), row.getTargetName(), row.getVoteCount()))
                        .limit(TOP_RESULT_LIMIT)
                        .toList());
    }

    private List<DesignEngagementResponse> mergeDesignEngagement() {
        Map<Long, DesignEngagementResponse> byDesignId = new LinkedHashMap<>();

        likeRepository.countLikesByCommunityDesign().forEach(row ->
                byDesignId.put(row.getDesignId(), new DesignEngagementResponse(
                        row.getDesignId(), row.getDesignName(), row.getCreatorId(), row.getCreatorUsername(),
                        row.getEngagementCount(), 0L, 0L)));

        commentRepository.countCommentsByCommunityDesign().forEach(row -> {
            DesignEngagementResponse existing = byDesignId.get(row.getDesignId());
            if (existing != null) {
                existing.setCommentCount(row.getEngagementCount());
            } else {
                byDesignId.put(row.getDesignId(), new DesignEngagementResponse(
                        row.getDesignId(), row.getDesignName(), row.getCreatorId(), row.getCreatorUsername(),
                        0L, row.getEngagementCount(), 0L));
            }
        });

        remixRepository.countRemixesByOriginalCommunityDesign().forEach(row -> {
            DesignEngagementResponse existing = byDesignId.get(row.getDesignId());
            if (existing != null) {
                existing.setRemixCount(row.getEngagementCount());
            } else {
                byDesignId.put(row.getDesignId(), new DesignEngagementResponse(
                        row.getDesignId(), row.getDesignName(), row.getCreatorId(), row.getCreatorUsername(),
                        0L, 0L, row.getEngagementCount()));
            }
        });

        return List.copyOf(byDesignId.values());
    }

    private List<DesignEngagementResponse> topBy(List<DesignEngagementResponse> engagement,
                                                 ToLongFunction<DesignEngagementResponse> metric) {
        return engagement.stream()
                .filter(row -> metric.applyAsLong(row) > 0)
                .sorted(Comparator.comparingLong(metric).reversed()
                        .thenComparing(DesignEngagementResponse::getDesignId))
                .limit(TOP_RESULT_LIMIT)
                .toList();
    }
}
