package com.custommarket.backend.repository;

import com.custommarket.backend.model.Remix;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RemixRepository extends JpaRepository<Remix, Long> {
    List<Remix> findByOriginalDesignId(Long originalDesignId);
    List<Remix> findByUserId(Long userId);
    boolean existsByOriginalDesignIdOrRemixedDesignId(Long originalDesignId, Long remixedDesignId);

    @Query("select count(r) from Remix r where r.originalDesign.visibility = com.custommarket.backend.model.DesignVisibility.COMMUNITY")
    long countRemixesOfCommunityDesigns();

    @Query("""
            select d.id as designId, d.name as designName,
                   u.id as creatorId, u.username as creatorUsername,
                   count(r.id) as engagementCount
            from Remix r
            join r.originalDesign d
            join d.user u
            where d.visibility = com.custommarket.backend.model.DesignVisibility.COMMUNITY
            group by d.id, d.name, u.id, u.username
            order by count(r.id) desc
            """)
    List<DesignRepository.DesignEngagementCount> countRemixesByOriginalCommunityDesign();
}
