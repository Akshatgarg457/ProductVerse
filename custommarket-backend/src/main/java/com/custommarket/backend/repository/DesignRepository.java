package com.custommarket.backend.repository;

import com.custommarket.backend.model.Design;
import com.custommarket.backend.model.DesignVisibility;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DesignRepository extends JpaRepository<Design, Long> {
    List<Design> findByVisibility(DesignVisibility visibility);
    List<Design> findByUserId(Long userId);
    Optional<Design> findByIdAndUserId(Long id, Long userId);
    List<Design> findByProductIdAndVisibility(Long productId, DesignVisibility visibility);
    long countByVisibility(DesignVisibility visibility);

    interface DesignEngagementCount {
        Long getDesignId();

        String getDesignName();

        Long getCreatorId();

        String getCreatorUsername();

        long getEngagementCount();
    }
}
