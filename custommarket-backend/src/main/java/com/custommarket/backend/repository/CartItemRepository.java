package com.custommarket.backend.repository;

import com.custommarket.backend.model.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    // Legacy methods expected by older tests (product-based lookup)
    Optional<CartItem> findByCartIdAndProductIdAndDesignIsNull(Long cartId, Long productId);
    Optional<CartItem> findByCartIdAndProductIdAndDesignId(Long cartId, Long productId, Long designId);
    List<CartItem> findByCartId(Long cartId);
    Optional<CartItem> findByCartIdAndVariantIdAndDesignId(Long cartId, Long variantId, Long designId);
    Optional<CartItem> findByCartIdAndVariantIdAndDesignIsNull(Long cartId, Long variantId);
    boolean existsByDesignId(Long designId);
}
