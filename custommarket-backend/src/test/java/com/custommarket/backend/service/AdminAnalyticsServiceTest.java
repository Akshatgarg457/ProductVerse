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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAnalyticsServiceTest {

    @Mock
    private DesignRepository designRepository;
    @Mock
    private LikeRepository likeRepository;
    @Mock
    private CommentRepository commentRepository;
    @Mock
    private RemixRepository remixRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private ProductVoteRepository productVoteRepository;

    @InjectMocks
    private AdminAnalyticsService adminAnalyticsService;

    private DesignRepository.DesignEngagementCount engagementRow(Long designId, String designName,
                                                                 Long creatorId, String creatorUsername,
                                                                 long count) {
        return new DesignRepository.DesignEngagementCount() {
            @Override
            public Long getDesignId() {
                return designId;
            }

            @Override
            public String getDesignName() {
                return designName;
            }

            @Override
            public Long getCreatorId() {
                return creatorId;
            }

            @Override
            public String getCreatorUsername() {
                return creatorUsername;
            }

            @Override
            public long getEngagementCount() {
                return count;
            }
        };
    }

    private ProductVoteRepository.TargetVoteCount voteRow(Long targetId, String targetName, long voteCount) {
        return new ProductVoteRepository.TargetVoteCount() {
            @Override
            public Long getTargetId() {
                return targetId;
            }

            @Override
            public String getTargetName() {
                return targetName;
            }

            @Override
            public long getVoteCount() {
                return voteCount;
            }
        };
    }

    private ProductVoteRepository.CategoryVoteCount categoryVoteRow(Long categoryId, String categoryName, long voteCount) {
        return new ProductVoteRepository.CategoryVoteCount() {
            @Override
            public Long getCategoryId() {
                return categoryId;
            }

            @Override
            public String getCategoryName() {
                return categoryName;
            }

            @Override
            public long getVoteCount() {
                return voteCount;
            }
        };
    }

    @Test
    void communityAnalyticsReturnsAggregatesAndMergedRankings() {
        when(designRepository.countByVisibility(DesignVisibility.COMMUNITY)).thenReturn(7L);
        when(likeRepository.countLikesOnCommunityDesigns()).thenReturn(25L);
        when(commentRepository.countCommentsOnCommunityDesigns()).thenReturn(40L);
        when(remixRepository.countRemixesOfCommunityDesigns()).thenReturn(9L);
        when(likeRepository.countLikesByCommunityDesign()).thenReturn(List.of(
                engagementRow(1L, "Sunset Tee", 11L, "john", 12L),
                engagementRow(2L, "Neon Hoodie", 12L, "emma", 5L)));
        when(commentRepository.countCommentsByCommunityDesign()).thenReturn(List.of(
                engagementRow(2L, "Neon Hoodie", 12L, "emma", 8L),
                engagementRow(3L, "Retro Mug", 13L, "alice", 3L)));
        when(remixRepository.countRemixesByOriginalCommunityDesign()).thenReturn(List.of(
                engagementRow(1L, "Sunset Tee", 11L, "john", 4L)));

        CommunityAnalyticsResponse response = adminAnalyticsService.getCommunityAnalytics();

        assertThat(response.getTotalCommunityDesigns()).isEqualTo(7L);
        assertThat(response.getTotalLikes()).isEqualTo(25L);
        assertThat(response.getTotalComments()).isEqualTo(40L);
        assertThat(response.getTotalRemixes()).isEqualTo(9L);

        assertThat(response.getMostLikedDesigns())
                .extracting(DesignEngagementResponse::getDesignId)
                .containsExactly(1L, 2L);
        assertThat(response.getMostLikedDesigns().get(0).getLikeCount()).isEqualTo(12L);
        assertThat(response.getMostLikedDesigns().get(0).getCreatorUsername()).isEqualTo("john");

        assertThat(response.getMostRemixedDesigns())
                .extracting(DesignEngagementResponse::getDesignId)
                .containsExactly(1L);
        assertThat(response.getMostRemixedDesigns().get(0).getRemixCount()).isEqualTo(4L);
        assertThat(response.getMostRemixedDesigns().get(0).getLikeCount()).isEqualTo(12L);
        assertThat(response.getMostRemixedDesigns().get(0).getCommentCount()).isZero();

        assertThat(response.getMostCommentedDesigns())
                .extracting(DesignEngagementResponse::getDesignId)
                .containsExactly(2L, 3L);
        assertThat(response.getMostCommentedDesigns().get(0).getLikeCount()).isEqualTo(5L);
        assertThat(response.getMostCommentedDesigns().get(0).getCommentCount()).isEqualTo(8L);
    }

    @Test
    void mostRemixedDesignsAreOrderedByRemixCountWithIdTieBreak() {
        when(remixRepository.countRemixesByOriginalCommunityDesign()).thenReturn(List.of(
                engagementRow(7L, "Stone Coaster", 13L, "alice", 3L),
                engagementRow(2L, "Neon Hoodie", 12L, "emma", 9L),
                engagementRow(5L, "Wave Poster", 14L, "bob", 3L)));

        CommunityAnalyticsResponse response = adminAnalyticsService.getCommunityAnalytics();

        assertThat(response.getMostRemixedDesigns())
                .extracting(DesignEngagementResponse::getDesignId)
                .containsExactly(2L, 5L, 7L);
    }

    @Test
    void mostCommentedDesignsAreOrderedByCommentCount() {
        when(commentRepository.countCommentsByCommunityDesign()).thenReturn(List.of(
                engagementRow(4L, "Galaxy Cap", 13L, "alice", 2L),
                engagementRow(8L, "Frost Bottle", 14L, "bob", 11L),
                engagementRow(6L, "Ember Plate", 15L, "carol", 7L)));

        CommunityAnalyticsResponse response = adminAnalyticsService.getCommunityAnalytics();

        assertThat(response.getMostCommentedDesigns())
                .extracting(DesignEngagementResponse::getDesignId)
                .containsExactly(8L, 6L, 4L);
    }

    @Test
    void marketplaceAnalyticsReturnsTotalsAndBoundedRankings() {
        when(productRepository.count()).thenReturn(15L);
        when(productVoteRepository.count()).thenReturn(50L);
        when(productVoteRepository.countByProductIdNotNull()).thenReturn(42L);
        when(productVoteRepository.countByDesignIdNotNull()).thenReturn(8L);
        when(productVoteRepository.countVotesByActiveProduct()).thenReturn(List.of(
                voteRow(1L, "Classic Tee", 20L),
                voteRow(2L, "Canvas Bag", 9L),
                voteRow(3L, "Coffee Mug", 7L),
                voteRow(4L, "Desk Mat", 5L),
                voteRow(5L, "Sticker Pack", 3L),
                voteRow(6L, "Hoodie", 1L)));
        when(productVoteRepository.countVotesByActiveProductCategory()).thenReturn(List.of(
                categoryVoteRow(1L, "Apparel", 30L),
                categoryVoteRow(2L, "Home & Living", 12L)));

        MarketplaceAnalyticsResponse response = adminAnalyticsService.getMarketplaceAnalytics();

        assertThat(response.getTotalProducts()).isEqualTo(15L);
        assertThat(response.getTotalVotes()).isEqualTo(50L);
        assertThat(response.getProductVotes()).isEqualTo(42L);
        assertThat(response.getDesignVotes()).isEqualTo(8L);

        assertThat(response.getMostVotedProducts())
                .extracting(ProductVoteCountResponse::getProductId)
                .containsExactly(1L, 2L, 3L, 4L, 5L);
        assertThat(response.getProductVoteCounts()).hasSize(6);
        assertThat(response.getProductVoteCounts().get(5).getVoteCount()).isEqualTo(1L);

        assertThat(response.getPopularCategories())
                .extracting(CategoryVoteCountResponse::getCategoryName)
                .containsExactly("Apparel", "Home & Living");
        assertThat(response.getPopularCategories().get(0).getVoteCount()).isEqualTo(30L);
    }

    @Test
    void returnsZerosAndEmptyRankingsForEmptyDatabase() {
        CommunityAnalyticsResponse community = adminAnalyticsService.getCommunityAnalytics();

        assertThat(community.getTotalCommunityDesigns()).isZero();
        assertThat(community.getTotalLikes()).isZero();
        assertThat(community.getTotalComments()).isZero();
        assertThat(community.getTotalRemixes()).isZero();
        assertThat(community.getMostLikedDesigns()).isEmpty();
        assertThat(community.getMostRemixedDesigns()).isEmpty();
        assertThat(community.getMostCommentedDesigns()).isEmpty();

        MarketplaceAnalyticsResponse marketplace = adminAnalyticsService.getMarketplaceAnalytics();

        assertThat(marketplace.getTotalProducts()).isZero();
        assertThat(marketplace.getTotalVotes()).isZero();
        assertThat(marketplace.getProductVotes()).isZero();
        assertThat(marketplace.getDesignVotes()).isZero();
        assertThat(marketplace.getMostVotedProducts()).isEmpty();
        assertThat(marketplace.getProductVoteCounts()).isEmpty();
        assertThat(marketplace.getPopularCategories()).isEmpty();

        AnalyticsOverviewResponse overview = adminAnalyticsService.getEngagementOverview();

        assertThat(overview.getTotalEngagement()).isZero();
        assertThat(overview.getMostEngagedDesigns()).isEmpty();
        assertThat(overview.getMostPopularProducts()).isEmpty();
    }

    @Test
    void overviewCalculatesTotalEngagementAsSumOfAllEngagementRecords() {
        when(likeRepository.countLikesOnCommunityDesigns()).thenReturn(10L);
        when(commentRepository.countCommentsOnCommunityDesigns()).thenReturn(6L);
        when(remixRepository.countRemixesOfCommunityDesigns()).thenReturn(4L);
        when(productVoteRepository.countByProductIdNotNull()).thenReturn(20L);
        when(productVoteRepository.countByDesignIdNotNull()).thenReturn(5L);

        AnalyticsOverviewResponse response = adminAnalyticsService.getEngagementOverview();

        assertThat(response.getTotalLikes()).isEqualTo(10L);
        assertThat(response.getTotalComments()).isEqualTo(6L);
        assertThat(response.getTotalRemixes()).isEqualTo(4L);
        assertThat(response.getProductVotes()).isEqualTo(20L);
        assertThat(response.getDesignVotes()).isEqualTo(5L);
        assertThat(response.getTotalEngagement()).isEqualTo(45L);
    }

    @Test
    void mostEngagedDesignsRankByCombinedEngagement() {
        when(likeRepository.countLikesByCommunityDesign()).thenReturn(List.of(
                engagementRow(1L, "Sunset Tee", 11L, "john", 5L),
                engagementRow(2L, "Neon Hoodie", 12L, "emma", 2L)));
        when(commentRepository.countCommentsByCommunityDesign()).thenReturn(List.of(
                engagementRow(2L, "Neon Hoodie", 12L, "emma", 6L)));
        when(remixRepository.countRemixesByOriginalCommunityDesign()).thenReturn(List.of(
                engagementRow(3L, "Retro Mug", 13L, "alice", 10L)));

        AnalyticsOverviewResponse response = adminAnalyticsService.getEngagementOverview();

        assertThat(response.getMostEngagedDesigns())
                .extracting(DesignEngagementResponse::getDesignId)
                .containsExactly(3L, 2L, 1L);

        DesignEngagementResponse top = response.getMostEngagedDesigns().get(0);
        assertThat(top.getLikeCount() + top.getCommentCount() + top.getRemixCount()).isEqualTo(10L);

        DesignEngagementResponse merged = response.getMostEngagedDesigns().get(1);
        assertThat(merged.getLikeCount()).isEqualTo(2L);
        assertThat(merged.getCommentCount()).isEqualTo(6L);
        assertThat(merged.getRemixCount()).isZero();
    }
}
