package com.custommarket.backend.repository;

import com.custommarket.backend.model.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByDesignId(Long designId);

    long countByDesignId(Long designId);

    @Query("select count(c) from Comment c where c.design.visibility = com.custommarket.backend.model.DesignVisibility.COMMUNITY")
    long countCommentsOnCommunityDesigns();

    @Query("""
            select d.id as designId, d.name as designName,
                   u.id as creatorId, u.username as creatorUsername,
                   count(c.id) as engagementCount
            from Comment c
            join c.design d
            join d.user u
            where d.visibility = com.custommarket.backend.model.DesignVisibility.COMMUNITY
            group by d.id, d.name, u.id, u.username
            order by count(c.id) desc
            """)
    List<DesignRepository.DesignEngagementCount> countCommentsByCommunityDesign();
}
