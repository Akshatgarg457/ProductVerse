package com.custommarket.backend.service;

import com.custommarket.backend.dto.DesignRequest;
import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.UpdateDesignRequest;
import com.custommarket.backend.model.Design;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.CartItemRepository;
import com.custommarket.backend.repository.CommentRepository;
import com.custommarket.backend.repository.DesignRepository;
import com.custommarket.backend.repository.LikeRepository;
import com.custommarket.backend.repository.OrderItemRepository;
import com.custommarket.backend.repository.ProductRepository;
import com.custommarket.backend.repository.ProductVoteRepository;
import com.custommarket.backend.repository.RemixRepository;
import com.custommarket.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DesignService {

    private final DesignRepository designRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final LikeRepository likeRepository;
    private final CommentRepository commentRepository;
    private final ProductVoteRepository productVoteRepository;
    private final RemixRepository remixRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderItemRepository orderItemRepository;

    @Transactional
    public DesignResponse createDesign(DesignRequest request) {
        Product product = findUsableProduct(request.getProductId());

        Design design = new Design();
        design.setName(request.getName().trim());
        design.setDesignData(request.getDesignData());
        design.setThumbnailUrl(request.getThumbnailUrl());
        design.setVisibility(request.getVisibility() != null
                ? request.getVisibility()
                : DesignVisibility.PRIVATE);
        design.setUser(getAuthenticatedUser());
        design.setProduct(product);

        return toResponse(designRepository.save(design));
    }

    @Transactional(readOnly = true)
    public List<DesignResponse> getMyDesigns() {
        User user = getAuthenticatedUser();
        return designRepository.findByUserId(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DesignResponse getMyDesign(Long id) {
        User user = getAuthenticatedUser();
        Design design = designRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found"));
        return toResponse(design);
    }

    @Transactional(readOnly = true)
    public List<DesignResponse> getPublicDesigns() {
        return designRepository.findByVisibility(DesignVisibility.COMMUNITY)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DesignResponse getDesignById(Long id) {
        User user = getAuthenticatedUser();
        Design design = findDesign(id);

        if (!isOwnedBy(design, user) && design.getVisibility() != DesignVisibility.COMMUNITY) {
            // Private designs of other users are treated as non-existent
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found");
        }

        return toResponse(design);
    }

    @Transactional(readOnly = true)
    public List<DesignResponse> getDesignsForProduct(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }

        return designRepository.findByProductIdAndVisibility(productId, DesignVisibility.COMMUNITY)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DesignResponse updateDesign(Long id, UpdateDesignRequest request) {
        Design design = findOwnedDesign(id);

        design.setName(request.getName().trim());
        design.setDesignData(request.getDesignData());
        design.setThumbnailUrl(request.getThumbnailUrl());

        return toResponse(designRepository.save(design));
    }

    @Transactional
    public DesignResponse publishDesign(Long id) {
        return changeVisibility(id, DesignVisibility.COMMUNITY);
    }

    @Transactional
    public DesignResponse makeDesignPrivate(Long id) {
        return changeVisibility(id, DesignVisibility.PRIVATE);
    }

    @Transactional
    public void deleteDesign(Long id) {
        Design design = findOwnedDesign(id);

        // Design is hard-deleted; referencing rows have no cascade, so deleting one
        // in use would fail with a raw FK violation instead of a meaningful error
        boolean referenced = likeRepository.countByDesignId(id) > 0
                || commentRepository.countByDesignId(id) > 0
                || productVoteRepository.countByDesignId(id) > 0
                || remixRepository.existsByOriginalDesignIdOrRemixedDesignId(id, id)
                || cartItemRepository.existsByDesignId(id)
                || orderItemRepository.existsByDesignId(id);

        if (referenced) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Design cannot be deleted because it has likes, comments, votes, remixes, cart items, or order records");
        }

        designRepository.delete(design);
    }

    private DesignResponse changeVisibility(Long id, DesignVisibility visibility) {
        Design design = findOwnedDesign(id);
        design.setVisibility(visibility);
        return toResponse(designRepository.save(design));
    }

    private Design findOwnedDesign(Long id) {
        User user = getAuthenticatedUser();
        Design design = findDesign(id);

        if (!isOwnedBy(design, user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to modify this design");
        }

        return design;
    }

    private Design findDesign(Long id) {
        return designRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found"));
    }

    private Product findUsableProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        if (Boolean.FALSE.equals(product.getActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product is not active");
        }

        return product;
    }

    private boolean isOwnedBy(Design design, User user) {
        return design.getUser() != null && design.getUser().getId().equals(user.getId());
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private DesignResponse toResponse(Design design) {
        User owner = design.getUser();
        Product product = design.getProduct();
        return new DesignResponse(
                design.getId(),
                design.getName(),
                design.getDesignData(),
                design.getThumbnailUrl(),
                design.getVisibility(),
                owner != null ? owner.getId() : null,
                owner != null ? owner.getUsername() : null,
                product != null ? product.getId() : null,
                product != null ? product.getName() : null,
                design.getOriginalDesign() != null ? design.getOriginalDesign().getId() : null,
                design.getCreatedAt(),
                design.getUpdatedAt()
        );
    }
}
