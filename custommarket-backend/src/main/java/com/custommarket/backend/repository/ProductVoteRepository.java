package com.custommarket.backend.repository;

import com.custommarket.backend.model.ProductVote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductVoteRepository extends JpaRepository<ProductVote, Long> {
    boolean existsByUserIdAndProductId(Long userId, Long productId);
    boolean existsByUserIdAndDesignId(Long userId, Long designId);
    Optional<ProductVote> findByUserIdAndProductId(Long userId, Long productId);
    Optional<ProductVote> findByUserIdAndDesignId(Long userId, Long designId);
    List<ProductVote> findByProductId(Long productId);
    List<ProductVote> findByDesignId(Long designId);
    long countByProductId(Long productId);
    long countByDesignId(Long designId);

    @Query("""
            select p.id as targetId, p.name as targetName, count(v.id) as voteCount
            from ProductVote v join v.product p
            where p.active = true
            group by p.id, p.name
            order by count(v.id) desc
            """)
    List<TargetVoteCount> countVotesByActiveProduct();

    @Query("""
            select d.id as targetId, d.name as targetName, count(v.id) as voteCount
            from ProductVote v join v.design d
            where d.visibility = com.custommarket.backend.model.DesignVisibility.COMMUNITY
            group by d.id, d.name
            order by count(v.id) desc
            """)
    List<TargetVoteCount> countVotesByCommunityDesign();

    long countByProductIdNotNull();

    long countByDesignIdNotNull();

    @Query("""
            select c.id as categoryId, c.name as categoryName, count(v.id) as voteCount
            from ProductVote v join v.product p join p.category c
            where p.active = true
            group by c.id, c.name
            order by count(v.id) desc
            """)
    List<CategoryVoteCount> countVotesByActiveProductCategory();

    interface TargetVoteCount {
        Long getTargetId();

        String getTargetName();

        long getVoteCount();
    }

    interface CategoryVoteCount {
        Long getCategoryId();

        String getCategoryName();

        long getVoteCount();
    }
}
