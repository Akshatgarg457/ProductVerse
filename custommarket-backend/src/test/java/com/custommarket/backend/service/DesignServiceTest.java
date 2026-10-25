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
class DesignServiceTest {

    @Mock
    private DesignRepository designRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private LikeRepository likeRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ProductVoteRepository productVoteRepository;

    @Mock
    private RemixRepository remixRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private DesignService designService;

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
    void createDesignAssociatesUserAndProductAndDefaultsToPrivate() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product()));
        when(designRepository.save(any(Design.class))).thenAnswer(invocation -> {
            Design design = invocation.getArgument(0);
            design.setId(50L);
            design.setCreatedAt(LocalDateTime.now());
            design.setUpdatedAt(LocalDateTime.now());
            return design;
        });

        DesignResponse response = designService.createDesign(request());

        assertEquals(50L, response.getId());
        assertEquals("john", response.getUsername());
        assertEquals(1L, response.getProductId());
        assertEquals(DesignVisibility.PRIVATE, response.getVisibility());
        assertEquals("{\"objects\":[]}", response.getDesignData());
    }

    @Test
    void createDesignAcceptsCommunityVisibility() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product()));
        when(designRepository.save(any(Design.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DesignRequest request = request();
        request.setVisibility(DesignVisibility.COMMUNITY);

        DesignResponse response = designService.createDesign(request);

        assertEquals(DesignVisibility.COMMUNITY, response.getVisibility());
    }

    @Test
    void createDesignRejectsMissingProduct() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        DesignRequest request = request();
        request.setProductId(99L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> designService.createDesign(request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Product not found", exception.getReason());
        verify(designRepository, never()).save(any());
    }

    @Test
    void createDesignRejectsInactiveProduct() {
        Product inactive = product();
        inactive.setActive(false);
        when(productRepository.findById(1L)).thenReturn(Optional.of(inactive));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> designService.createDesign(request())
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Product is not active", exception.getReason());
        verify(designRepository, never()).save(any());
    }

    @Test
    void getMyDesignsReturnsOnlyUserDesigns() {
        when(designRepository.findByUserId(7L)).thenReturn(List.of(design()));

        List<DesignResponse> responses = designService.getMyDesigns();

        assertEquals(1, responses.size());
        assertEquals("My Tee Design", responses.get(0).getName());
    }

    @Test
    void getMyDesignReturnsOwnedDesign() {
        when(designRepository.findByIdAndUserId(50L, 7L)).thenReturn(Optional.of(design()));

        DesignResponse response = designService.getMyDesign(50L);

        assertEquals(50L, response.getId());
        assertEquals(7L, response.getUserId());
    }

    @Test
    void getMyDesignHidesOtherUsersDesigns() {
        when(designRepository.findByIdAndUserId(50L, 7L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> designService.getMyDesign(50L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getDesignByIdAllowsOwnerToViewPrivateDesign() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(design()));

        DesignResponse response = designService.getDesignById(50L);

        assertEquals(DesignVisibility.PRIVATE, response.getVisibility());
    }

    @Test
    void getDesignByIdHidesPrivateDesignFromOtherUsers() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", null, List.of())
        );
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(otherUser()));
        when(designRepository.findById(50L)).thenReturn(Optional.of(design()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> designService.getDesignById(50L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getDesignByIdReturnsCommunityDesignToOtherUsers() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", null, List.of())
        );
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(otherUser()));

        Design communityDesign = design();
        communityDesign.setVisibility(DesignVisibility.COMMUNITY);
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign));

        DesignResponse response = designService.getDesignById(50L);

        assertEquals(DesignVisibility.COMMUNITY, response.getVisibility());
    }

    @Test
    void getPublicDesignsReturnsCommunityDesigns() {
        Design communityDesign = design();
        communityDesign.setVisibility(DesignVisibility.COMMUNITY);
        when(designRepository.findByVisibility(DesignVisibility.COMMUNITY))
                .thenReturn(List.of(communityDesign));

        List<DesignResponse> responses = designService.getPublicDesigns();

        assertEquals(1, responses.size());
        assertEquals(DesignVisibility.COMMUNITY, responses.get(0).getVisibility());
    }

    @Test
    void getDesignsForProductReturnsCommunityDesigns() {
        when(productRepository.existsById(1L)).thenReturn(true);
        Design communityDesign = design();
        communityDesign.setVisibility(DesignVisibility.COMMUNITY);
        when(designRepository.findByProductIdAndVisibility(1L, DesignVisibility.COMMUNITY))
                .thenReturn(List.of(communityDesign));

        List<DesignResponse> responses = designService.getDesignsForProduct(1L);

        assertEquals(1, responses.size());
        assertEquals(DesignVisibility.COMMUNITY, responses.get(0).getVisibility());
    }

    @Test
    void getDesignsForProductRejectsMissingProduct() {
        when(productRepository.existsById(99L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> designService.getDesignsForProduct(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updateDesignAppliesChangesForOwner() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(design()));
        when(designRepository.save(any(Design.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateDesignRequest request = new UpdateDesignRequest(
                "Renamed Design",
                "{\"objects\":[{\"type\":\"text\"}]}",
                "https://img/new-thumb"
        );

        DesignResponse response = designService.updateDesign(50L, request);

        assertEquals("Renamed Design", response.getName());
        assertEquals("{\"objects\":[{\"type\":\"text\"}]}", response.getDesignData());
        assertEquals("https://img/new-thumb", response.getThumbnailUrl());
    }

    @Test
    void updateDesignRejectsNonOwner() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", null, List.of())
        );
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(otherUser()));
        when(designRepository.findById(50L)).thenReturn(Optional.of(design()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> designService.updateDesign(50L, new UpdateDesignRequest("Hacked", "{}", null))
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(designRepository, never()).save(any());
    }

    @Test
    void updateDesignRejectsMissingDesign() {
        when(designRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> designService.updateDesign(99L, new UpdateDesignRequest("X", "{}", null))
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void publishDesignSetsVisibilityToCommunity() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(design()));
        when(designRepository.save(any(Design.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DesignResponse response = designService.publishDesign(50L);

        assertEquals(DesignVisibility.COMMUNITY, response.getVisibility());
    }

    @Test
    void makeDesignPrivateSetsVisibilityToPrivate() {
        Design communityDesign = design();
        communityDesign.setVisibility(DesignVisibility.COMMUNITY);
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign));
        when(designRepository.save(any(Design.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DesignResponse response = designService.makeDesignPrivate(50L);

        assertEquals(DesignVisibility.PRIVATE, response.getVisibility());
    }

    @Test
    void publishDesignRejectsNonOwner() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", null, List.of())
        );
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(otherUser()));
        when(designRepository.findById(50L)).thenReturn(Optional.of(design()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> designService.publishDesign(50L)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void deleteDesignRemovesOwnedDesign() {
        Design design = design();
        when(designRepository.findById(50L)).thenReturn(Optional.of(design));

        designService.deleteDesign(50L);

        verify(designRepository).delete(design);
    }

    @Test
    void deleteDesignRejectsReferencedDesign() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(design()));
        when(likeRepository.countByDesignId(50L)).thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> designService.deleteDesign(50L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(
                "Design cannot be deleted because it has likes, comments, votes, remixes, cart items, or order records",
                exception.getReason());
        verify(designRepository, never()).delete(any(Design.class));
    }

    @Test
    void deleteDesignRejectsNonOwner() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", null, List.of())
        );
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(otherUser()));
        when(designRepository.findById(50L)).thenReturn(Optional.of(design()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> designService.deleteDesign(50L)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(designRepository, never()).delete(any(Design.class));
    }

    private DesignRequest request() {
        return new DesignRequest(
                "My Tee Design",
                1L,
                "{\"objects\":[]}",
                "https://img/thumb",
                null
        );
    }

    private User user() {
        User user = new User();
        user.setId(7L);
        user.setUsername("john");
        return user;
    }

    private User otherUser() {
        User user = new User();
        user.setId(8L);
        user.setUsername("alice");
        return user;
    }

    private Product product() {
        Product product = new Product();
        product.setId(1L);
        product.setName("Classic Tee");
        product.setBasePrice(new BigDecimal("19.99"));
        product.setActive(true);
        return product;
    }

    private Design design() {
        Design design = new Design();
        design.setId(50L);
        design.setName("My Tee Design");
        design.setDesignData("{\"objects\":[]}");
        design.setThumbnailUrl("https://img/thumb");
        design.setVisibility(DesignVisibility.PRIVATE);
        design.setUser(user());
        design.setProduct(product());
        design.setCreatedAt(LocalDateTime.now());
        design.setUpdatedAt(LocalDateTime.now());
        return design;
    }
}
