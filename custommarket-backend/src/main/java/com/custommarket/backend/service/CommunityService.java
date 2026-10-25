package com.custommarket.backend.service;

import com.custommarket.backend.dto.CommentRequest;
import com.custommarket.backend.dto.CommentResponse;
import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.LikeResponse;
import com.custommarket.backend.dto.RemixRequest;
import com.custommarket.backend.dto.RemixResponse;
import com.custommarket.backend.model.Comment;
import com.custommarket.backend.model.Design;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.model.Like;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.Remix;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.CommentRepository;
import com.custommarket.backend.repository.DesignRepository;
import com.custommarket.backend.repository.LikeRepository;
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
public class CommunityService {

    private final DesignRepository designRepository;
    private final LikeRepository likeRepository;
    private final CommentRepository commentRepository;
    private final RemixRepository remixRepository;
    private final UserRepository userRepository;

    @Transactional
    public LikeResponse likeDesign(Long designId) {
        User user = getAuthenticatedUser();
        Design design = findViewableDesign(designId, user);

        if (likeRepository.existsByUserIdAndDesignId(user.getId(), designId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Design already liked");
        }

        Like like = new Like();
        like.setUser(user);
        like.setDesign(design);
        return toResponse(likeRepository.save(like));
    }

    @Transactional
    public void unlikeDesign(Long designId) {
        User user = getAuthenticatedUser();
        findDesign(designId);

        Like like = likeRepository.findByUserIdAndDesignId(user.getId(), designId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Like not found"));
        likeRepository.delete(like);
    }

    @Transactional(readOnly = true)
    public List<LikeResponse> getLikesForDesign(Long designId) {
        User user = getAuthenticatedUser();
        findViewableDesign(designId, user);
        return likeRepository.findByDesignId(designId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getLikeCount(Long designId) {
        User user = getAuthenticatedUser();
        findViewableDesign(designId, user);
        return likeRepository.countByDesignId(designId);
    }

    @Transactional
    public CommentResponse addComment(Long designId, CommentRequest request) {
        User user = getAuthenticatedUser();
        Design design = findViewableDesign(designId, user);

        Comment comment = new Comment();
        comment.setUser(user);
        comment.setDesign(design);
        comment.setContent(request.getContent().trim());
        return toResponse(commentRepository.save(comment));
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getCommentsForDesign(Long designId) {
        User user = getAuthenticatedUser();
        findViewableDesign(designId, user);
        return commentRepository.findByDesignId(designId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CommentResponse updateComment(Long commentId, CommentRequest request) {
        Comment comment = findOwnedComment(commentId);
        comment.setContent(request.getContent().trim());
        return toResponse(commentRepository.save(comment));
    }

    @Transactional
    public void deleteComment(Long commentId) {
        Comment comment = findOwnedComment(commentId);
        commentRepository.delete(comment);
    }

    @Transactional
    public DesignResponse remixDesign(Long designId, RemixRequest request) {
        User user = getAuthenticatedUser();
        Design original = findDesign(designId);

        if (original.getVisibility() != DesignVisibility.COMMUNITY) {
            // Only publicly published designs can be remixed; non-community designs
            // are treated as non-existent for everyone, including the owner
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found");
        }

        Design remix = new Design();
        remix.setName(resolveRemixName(original, request));
        remix.setDesignData(original.getDesignData());
        remix.setThumbnailUrl(original.getThumbnailUrl());
        remix.setVisibility(DesignVisibility.PRIVATE);
        remix.setUser(user);
        remix.setProduct(original.getProduct());
        remix.setOriginalDesign(original);
        Design savedRemix = designRepository.save(remix);

        Remix record = new Remix();
        record.setUser(user);
        record.setOriginalDesign(original);
        record.setRemixedDesign(savedRemix);
        remixRepository.save(record);

        return toDesignResponse(savedRemix);
    }

    @Transactional(readOnly = true)
    public List<RemixResponse> getRemixesForDesign(Long designId) {
        User user = getAuthenticatedUser();
        findViewableDesign(designId, user);
        return remixRepository.findByOriginalDesignId(designId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private String resolveRemixName(Design original, RemixRequest request) {
        if (request != null && request.getName() != null && !request.getName().isBlank()) {
            return request.getName().trim();
        }
        return original.getName() + " (Remix)";
    }

    private Design findViewableDesign(Long designId, User user) {
        Design design = findDesign(designId);

        boolean ownedByUser = design.getUser() != null && design.getUser().getId().equals(user.getId());
        if (!ownedByUser && design.getVisibility() != DesignVisibility.COMMUNITY) {
            // Private designs of other users are treated as non-existent
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found");
        }

        return design;
    }

    private Comment findOwnedComment(Long commentId) {
        User user = getAuthenticatedUser();
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));

        if (comment.getUser() == null || !comment.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to modify this comment");
        }

        return comment;
    }

    private Design findDesign(Long id) {
        return designRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found"));
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private LikeResponse toResponse(Like like) {
        User user = like.getUser();
        return new LikeResponse(
                like.getId(),
                like.getDesign() != null ? like.getDesign().getId() : null,
                user != null ? user.getId() : null,
                user != null ? user.getUsername() : null,
                like.getCreatedAt()
        );
    }

    private CommentResponse toResponse(Comment comment) {
        User user = comment.getUser();
        return new CommentResponse(
                comment.getId(),
                comment.getDesign() != null ? comment.getDesign().getId() : null,
                user != null ? user.getId() : null,
                user != null ? user.getUsername() : null,
                comment.getContent(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }

    private RemixResponse toResponse(Remix remix) {
        User user = remix.getUser();
        Design remixedDesign = remix.getRemixedDesign();
        return new RemixResponse(
                remix.getId(),
                user != null ? user.getId() : null,
                user != null ? user.getUsername() : null,
                remix.getOriginalDesign() != null ? remix.getOriginalDesign().getId() : null,
                remixedDesign != null ? remixedDesign.getId() : null,
                remixedDesign != null ? remixedDesign.getName() : null,
                remixedDesign != null ? remixedDesign.getVisibility() : null,
                remix.getCreatedAt()
        );
    }

    private DesignResponse toDesignResponse(Design design) {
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
