package com.custommarket.backend.service;

import com.custommarket.backend.dto.ProductVoteResponse;
import com.custommarket.backend.model.Design;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.model.Product;
import com.custommarket.backend.model.ProductVote;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.DesignRepository;
import com.custommarket.backend.repository.ProductRepository;
import com.custommarket.backend.repository.ProductVoteRepository;
import com.custommarket.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class VotingService {

    private final ProductVoteRepository productVoteRepository;
    private final ProductRepository productRepository;
    private final DesignRepository designRepository;
    private final UserRepository userRepository;

    @Transactional
    public ProductVoteResponse voteForProduct(Long productId) {
        User user = getAuthenticatedUser();
        Product product = findEligibleProduct(productId);

        if (productVoteRepository.existsByUserIdAndProductId(user.getId(), productId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Product already voted");
        }

        ProductVote vote = new ProductVote();
        vote.setUser(user);
        vote.setProduct(product);
        return toResponse(productVoteRepository.save(vote));
    }

    @Transactional
    public void removeProductVote(Long productId) {
        User user = getAuthenticatedUser();
        ProductVote vote = productVoteRepository.findByUserIdAndProductId(user.getId(), productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vote not found"));
        productVoteRepository.delete(vote);
    }

    @Transactional(readOnly = true)
    public long getProductVoteCount(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }
        return productVoteRepository.countByProductId(productId);
    }

    @Transactional
    public ProductVoteResponse voteForDesign(Long designId) {
        User user = getAuthenticatedUser();
        Design design = findVotableDesign(designId, user);

        if (productVoteRepository.existsByUserIdAndDesignId(user.getId(), designId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Design already voted");
        }

        ProductVote vote = new ProductVote();
        vote.setUser(user);
        vote.setDesign(design);
        return toResponse(productVoteRepository.save(vote));
    }

    @Transactional
    public void removeDesignVote(Long designId) {
        User user = getAuthenticatedUser();
        ProductVote vote = productVoteRepository.findByUserIdAndDesignId(user.getId(), designId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vote not found"));
        productVoteRepository.delete(vote);
    }

    @Transactional(readOnly = true)
    public long getDesignVoteCount(Long designId) {
        User user = getAuthenticatedUser();
        findVotableDesign(designId, user);
        return productVoteRepository.countByDesignId(designId);
    }

    private Product findEligibleProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        if (Boolean.FALSE.equals(product.getActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product is not active");
        }

        return product;
    }

    private Design findVotableDesign(Long designId, User user) {
        Design design = designRepository.findById(designId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found"));

        boolean ownedByUser = design.getUser() != null && design.getUser().getId().equals(user.getId());
        if (design.getVisibility() != DesignVisibility.COMMUNITY && !ownedByUser) {
            // Private designs of other users are treated as non-existent
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found");
        }

        if (design.getVisibility() != DesignVisibility.COMMUNITY) {
            // Only publicly published designs are votable, even for their owner
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found");
        }

        return design;
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private ProductVoteResponse toResponse(ProductVote vote) {
        User user = vote.getUser();
        return new ProductVoteResponse(
                vote.getId(),
                user != null ? user.getId() : null,
                user != null ? user.getUsername() : null,
                vote.getProduct() != null ? vote.getProduct().getId() : null,
                vote.getDesign() != null ? vote.getDesign().getId() : null,
                vote.getCreatedAt()
        );
    }
}
