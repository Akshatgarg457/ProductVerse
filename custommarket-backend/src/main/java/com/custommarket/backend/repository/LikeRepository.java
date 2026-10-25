package com.custommarket.backend.repository;

import com.custommarket.backend.model.Like;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LikeRepository extends JpaRepository<Like, Long> {
    boolean existsByUserIdAndDesignId(Long userId, Long designId);
    Optional<Like> findByUserIdAndDesignId(Long userId, Long designId);
    List<Like> findByDesignId(Long designId);
    long countByDesignId(Long designId);

    @Query("select count(l) from Like l where l.design.visibility = com.custommarket.backend.model.DesignVisibility.COMMUNITY")
    long countLikesOnCommunityDesigns();

    @Query("""
            select d.id as designId, d.name as designName,
                   u.id as creatorId, u.username as creatorUsername,
                   count(l.id) as engagementCount
            from Like l
            join l.design d
            join d.user u
            where d.visibility = com.custommarket.backend.model.DesignVisibility.COMMUNITY
            group by d.id, d.name, u.id, u.username
            order by count(l.id) desc
            """)
    List<DesignRepository.DesignEngagementCount> countLikesByCommunityDesign();
}
