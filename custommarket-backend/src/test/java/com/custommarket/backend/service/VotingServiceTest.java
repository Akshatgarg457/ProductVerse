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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VotingServiceTest {

    @Mock
    private ProductVoteRepository productVoteRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private DesignRepository designRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private VotingService votingService;

    @BeforeEach
    void setUpAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("john", null, List.of())
        );
        lenient().when(userRepository.findByUsername("john")).thenReturn(Optional.of(user()));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void voteForProductCreatesVote() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product(true)));
        when(productVoteRepository.existsByUserIdAndProductId(7L, 1L)).thenReturn(false);
        when(productVoteRepository.save(any(ProductVote.class))).thenAnswer(invocation -> {
            ProductVote vote = invocation.getArgument(0);
            vote.setId(300L);
            vote.setCreatedAt(LocalDateTime.now());
            return vote;
        });

        ProductVoteResponse response = votingService.voteForProduct(1L);

        assertEquals(300L, response.getId());
        assertEquals(1L, response.getProductId());
        assertEquals(7L, response.getUserId());
        assertEquals("john", response.getUsername());
    }

    @Test
    void voteForProductRejectsDuplicateVote() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product(true)));
        when(productVoteRepository.existsByUserIdAndProductId(7L, 1L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.voteForProduct(1L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Product already voted", exception.getReason());
        verify(productVoteRepository, never()).save(any());
    }

    @Test
    void voteForProductRejectsMissingProduct() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.voteForProduct(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Product not found", exception.getReason());
    }

    @Test
    void voteForProductRejectsInactiveProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product(false)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.voteForProduct(1L)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Product is not active", exception.getReason());
        verify(productVoteRepository, never()).save(any());
    }

    @Test
    void removeProductVoteDeletesVote() {
        ProductVote vote = new ProductVote(300L, user(), product(true), null, LocalDateTime.now());
        when(productVoteRepository.findByUserIdAndProductId(7L, 1L)).thenReturn(Optional.of(vote));

        votingService.removeProductVote(1L);

        verify(productVoteRepository).delete(vote);
    }

    @Test
    void removeProductVoteRejectsMissingVote() {
        when(productVoteRepository.findByUserIdAndProductId(7L, 1L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.removeProductVote(1L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Vote not found", exception.getReason());
    }

    @Test
    void getProductVoteCountReturnsCount() {
        when(productRepository.existsById(1L)).thenReturn(true);
        when(productVoteRepository.countByProductId(1L)).thenReturn(42L);

        assertEquals(42L, votingService.getProductVoteCount(1L));
    }

    @Test
    void getProductVoteCountRejectsMissingProduct() {
        when(productRepository.existsById(99L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.getProductVoteCount(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void voteForDesignCreatesVote() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(productVoteRepository.existsByUserIdAndDesignId(7L, 50L)).thenReturn(false);
        when(productVoteRepository.save(any(ProductVote.class))).thenAnswer(invocation -> {
            ProductVote vote = invocation.getArgument(0);
            vote.setId(301L);
            vote.setCreatedAt(LocalDateTime.now());
            return vote;
        });

        ProductVoteResponse response = votingService.voteForDesign(50L);

        assertEquals(301L, response.getId());
        assertEquals(50L, response.getDesignId());
        assertEquals("john", response.getUsername());
    }

    @Test
    void voteForDesignRejectsDuplicateVote() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(productVoteRepository.existsByUserIdAndDesignId(7L, 50L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.voteForDesign(50L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Design already voted", exception.getReason());
        verify(productVoteRepository, never()).save(any());
    }

    @Test
    void voteForDesignRejectsMissingDesign() {
        when(designRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.voteForDesign(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void voteForDesignRejectsPrivateDesignOfOtherUser() {
        Design privateDesign = communityDesign();
        privateDesign.setVisibility(DesignVisibility.PRIVATE);
        when(designRepository.findById(50L)).thenReturn(Optional.of(privateDesign));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.voteForDesign(50L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(productVoteRepository, never()).save(any());
    }

    @Test
    void voteForDesignRejectsOwnPrivateDesign() {
        Design ownPrivate = communityDesign();
        ownPrivate.setUser(user());
        ownPrivate.setVisibility(DesignVisibility.PRIVATE);
        when(designRepository.findById(50L)).thenReturn(Optional.of(ownPrivate));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.voteForDesign(50L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(productVoteRepository, never()).save(any());
    }

    @Test
    void removeDesignVoteDeletesVote() {
        ProductVote vote = new ProductVote(301L, user(), null, communityDesign(), LocalDateTime.now());
        when(productVoteRepository.findByUserIdAndDesignId(7L, 50L)).thenReturn(Optional.of(vote));

        votingService.removeDesignVote(50L);

        verify(productVoteRepository).delete(vote);
    }

    @Test
    void removeDesignVoteRejectsMissingVote() {
        when(productVoteRepository.findByUserIdAndDesignId(7L, 50L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.removeDesignVote(50L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Vote not found", exception.getReason());
    }

    @Test
    void getDesignVoteCountReturnsCount() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(productVoteRepository.countByDesignId(50L)).thenReturn(9L);

        assertEquals(9L, votingService.getDesignVoteCount(50L));
    }

    @Test
    void getDesignVoteCountRejectsPrivateDesign() {
        Design privateDesign = communityDesign();
        privateDesign.setVisibility(DesignVisibility.PRIVATE);
        when(designRepository.findById(50L)).thenReturn(Optional.of(privateDesign));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> votingService.getDesignVoteCount(50L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private User user() {
        User user = new User();
        user.setId(7L);
        user.setUsername("john");
        return user;
    }

    private Product product(boolean active) {
        Product product = new Product();
        product.setId(1L);
        product.setName("Classic Tee");
        product.setBasePrice(new BigDecimal("19.99"));
        product.setActive(active);
        return product;
    }

    private Design communityDesign() {
        Design design = new Design();
        design.setId(50L);
        design.setName("Cool Tee");
        design.setDesignData("{\"objects\":[]}");
        design.setVisibility(DesignVisibility.COMMUNITY);
        User alice = new User();
        alice.setId(8L);
        alice.setUsername("alice");
        design.setUser(alice);
        return design;
    }
}
