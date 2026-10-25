package com.custommarket.backend.service;

import com.custommarket.backend.dto.CartItemRequest;
import com.custommarket.backend.dto.CartItemResponse;
import com.custommarket.backend.dto.CartItemUpdateRequest;
import com.custommarket.backend.dto.CartResponse;
import com.custommarket.backend.model.Cart;
import com.custommarket.backend.model.CartItem;
import com.custommarket.backend.model.Design;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.ProductVariant;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.CartItemRepository;
import com.custommarket.backend.repository.CartRepository;
import com.custommarket.backend.repository.DesignRepository;
import com.custommarket.backend.repository.ProductVariantRepository;
import com.custommarket.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository productVariantRepository;
    private final DesignRepository designRepository;
    private final UserRepository userRepository;

    @Transactional
    public CartResponse getCart() {
        User user = getAuthenticatedUser();
        return toCartResponse(getOrCreateCart(user));
    }

    @Transactional
    public CartItemResponse addItem(CartItemRequest request) {
        ProductVariant variant = productVariantRepository.findById(request.getVariantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product variant not found"));

        Product product = variant.getProduct();
        if (Boolean.FALSE.equals(product.getActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product is not active");
        }

        User user = getAuthenticatedUser();
        Cart cart = getOrCreateCart(user);

        Design design = resolveAttachableDesign(request.getDesignId(), product, user);

        // A normal entry keys by (cart, product); a customized entry keys by (cart, product, design),
        // so a repeated variant of the same product+design updates the existing row instead of duplicating it
        CartItem item = design == null
                ? cartItemRepository.findByCartIdAndVariantIdAndDesignIsNull(cart.getId(), variant.getId())
                        .orElseGet(() -> {
                            CartItem created = new CartItem();
                            created.setCart(cart);
                            created.setProduct(product);
                            return created;
                        })
                : cartItemRepository.findByCartIdAndVariantIdAndDesignId(cart.getId(), variant.getId(), design.getId())
                        .orElseGet(() -> {
                            CartItem created = new CartItem();
                            created.setCart(cart);
                            created.setProduct(product);
                            created.setDesign(design);
                            return created;
                        });

        int newQuantity = (item.getId() == null ? 0 : item.getQuantity()) + request.getQuantity();
        // Rows key by (product, design) and are re-priced to the newest variant, so the merged
        // total is the quantity that must fit the requested variant's stock
        if (newQuantity > variant.getStock()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Insufficient stock: only " + variant.getStock() + " available for this variant");
        }
        item.setVariant(variant);
        item.setQuantity(newQuantity);
        item.setPrice(variant.getPrice());
        return toItemResponse(cartItemRepository.save(item));
    }

    // A design may only be attached to a cart entry for the product the design customizes, and only
    // when the buyer owns it or it is published to the community — other users' private designs stay 404
    private Design resolveAttachableDesign(Long designId, Product product, User user) {
        if (designId == null) {
            return null;
        }

        Design design = designRepository.findById(designId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found"));

        boolean ownedByUser = design.getUser() != null && user.getId().equals(design.getUser().getId());
        if (!ownedByUser && design.getVisibility() != DesignVisibility.COMMUNITY) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found");
        }

        if (design.getProduct() == null || !design.getProduct().getId().equals(product.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Design does not belong to this product");
        }

        return design;
    }

    @Transactional
    public CartItemResponse updateItem(Long itemId, CartItemUpdateRequest request) {
        CartItem item = findOwnedItem(itemId);
        // Validate stock against the item's variant if present
        ProductVariant variant = item.getVariant();
        if (variant != null && request.getQuantity() > variant.getStock()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Insufficient stock: only " + variant.getStock() + " available for this variant");
        }
        item.setQuantity(request.getQuantity());
        return toItemResponse(cartItemRepository.save(item));
    }

    @Transactional
    public void removeItem(Long itemId) {
        CartItem item = findOwnedItem(itemId);
        cartItemRepository.delete(item);
    }

    @Transactional
    public void clearCart() {
        User user = getAuthenticatedUser();
        Cart cart = getOrCreateCart(user);
        List<CartItem> items = cartItemRepository.findByCartId(cart.getId());
        cartItemRepository.deleteAll(items);
    }

    private CartItem findOwnedItem(Long itemId) {
        User user = getAuthenticatedUser();
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart item not found"));

        Cart cart = item.getCart();
        if (cart == null || cart.getUser() == null || !cart.getUser().getId().equals(user.getId())) {
            // Items in another user's cart are treated as non-existent
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart item not found");
        }
        return item;
    }

    private Cart getOrCreateCart(User user) {
        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Cart cart = new Cart();
                    cart.setUser(user);
                    return cartRepository.save(cart);
                });
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private CartResponse toCartResponse(Cart cart) {
        List<CartItemResponse> items = cartItemRepository.findByCartId(cart.getId())
                .stream()
                .map(this::toItemResponse)
                .toList();

        BigDecimal total = items.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(
                cart.getId(),
                cart.getUser() != null ? cart.getUser().getId() : null,
                items,
                total
        );
    }

    private CartItemResponse toItemResponse(CartItem item) {
        BigDecimal subtotal = item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        return new CartItemResponse(
                item.getId(),
                item.getProduct() != null ? item.getProduct().getId() : null,
                item.getProduct() != null ? item.getProduct().getName() : null,
                item.getVariant() != null ? item.getVariant().getId() : null,
                item.getVariant() != null ? item.getVariant().getColor() : null,
                item.getVariant() != null ? item.getVariant().getSize() : null,
                item.getDesign() != null ? item.getDesign().getId() : null,
                item.getQuantity(),
                item.getPrice(),
                subtotal,
                item.getCreatedAt()
        );
    }
}
