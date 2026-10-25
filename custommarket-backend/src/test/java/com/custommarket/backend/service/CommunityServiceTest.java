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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommunityServiceTest {

    @Mock
    private DesignRepository designRepository;

    @Mock
    private LikeRepository likeRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private RemixRepository remixRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CommunityService communityService;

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
    void likeDesignLikesCommunityDesign() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(likeRepository.existsByUserIdAndDesignId(7L, 50L)).thenReturn(false);
        when(likeRepository.save(any(Like.class))).thenAnswer(invocation -> {
            Like like = invocation.getArgument(0);
            like.setId(100L);
            like.setCreatedAt(LocalDateTime.now());
            return like;
        });

        LikeResponse response = communityService.likeDesign(50L);

        assertEquals(100L, response.getId());
        assertEquals(50L, response.getDesignId());
        assertEquals(7L, response.getUserId());
        assertEquals("john", response.getUsername());
    }

    @Test
    void likeDesignRejectsDuplicateLike() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(likeRepository.existsByUserIdAndDesignId(7L, 50L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.likeDesign(50L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Design already liked", exception.getReason());
        verify(likeRepository, never()).save(any());
    }

    @Test
    void likeDesignRejectsMissingDesign() {
        when(designRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.likeDesign(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Design not found", exception.getReason());
        verify(likeRepository, never()).save(any());
    }

    @Test
    void likeDesignRejectsPrivateDesignOfOtherUser() {
        Design privateDesign = communityDesign();
        privateDesign.setVisibility(DesignVisibility.PRIVATE);
        when(designRepository.findById(50L)).thenReturn(Optional.of(privateDesign));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.likeDesign(50L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Design not found", exception.getReason());
        verify(likeRepository, never()).save(any());
    }

    @Test
    void likeDesignAllowsOwnerToLikeOwnPrivateDesign() {
        Design ownPrivate = communityDesign();
        ownPrivate.setUser(user());
        ownPrivate.setVisibility(DesignVisibility.PRIVATE);
        when(designRepository.findById(50L)).thenReturn(Optional.of(ownPrivate));
        when(likeRepository.existsByUserIdAndDesignId(7L, 50L)).thenReturn(false);
        when(likeRepository.save(any(Like.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LikeResponse response = communityService.likeDesign(50L);

        assertEquals("john", response.getUsername());
    }

    @Test
    void unlikeDesignRemovesLike() {
        Like like = new Like(100L, user(), communityDesign(), LocalDateTime.now());
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(likeRepository.findByUserIdAndDesignId(7L, 50L)).thenReturn(Optional.of(like));

        communityService.unlikeDesign(50L);

        verify(likeRepository).delete(like);
    }

    @Test
    void unlikeDesignRejectsLikeNotFound() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(likeRepository.findByUserIdAndDesignId(7L, 50L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.unlikeDesign(50L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Like not found", exception.getReason());
        verify(likeRepository, never()).delete(any());
    }

    @Test
    void unlikeDesignRejectsMissingDesign() {
        when(designRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.unlikeDesign(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Design not found", exception.getReason());
    }

    @Test
    void getLikesForDesignReturnsLikes() {
        Like like = new Like(100L, user(), communityDesign(), LocalDateTime.now());
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(likeRepository.findByDesignId(50L)).thenReturn(List.of(like));

        List<LikeResponse> responses = communityService.getLikesForDesign(50L);

        assertEquals(1, responses.size());
        assertEquals("john", responses.get(0).getUsername());
    }

    @Test
    void getLikesForDesignRejectsPrivateDesignOfOtherUser() {
        Design privateDesign = communityDesign();
        privateDesign.setVisibility(DesignVisibility.PRIVATE);
        when(designRepository.findById(50L)).thenReturn(Optional.of(privateDesign));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.getLikesForDesign(50L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getLikeCountReturnsCount() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(likeRepository.countByDesignId(50L)).thenReturn(5L);

        assertEquals(5L, communityService.getLikeCount(50L));
    }

    @Test
    void addCommentCreatesCommentAndTrimsContent() {
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> {
            Comment comment = invocation.getArgument(0);
            comment.setId(200L);
            comment.setCreatedAt(LocalDateTime.now());
            comment.setUpdatedAt(LocalDateTime.now());
            return comment;
        });

        CommentResponse response = communityService.addComment(50L, commentRequest("  Nice work!  "));

        assertEquals(200L, response.getId());
        assertEquals(50L, response.getDesignId());
        assertEquals("john", response.getUsername());
        assertEquals("Nice work!", response.getContent());

        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentRepository).save(captor.capture());
        assertEquals("Nice work!", captor.getValue().getContent());
    }

    @Test
    void addCommentRejectsMissingDesign() {
        when(designRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.addComment(99L, commentRequest("Nice work!"))
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(commentRepository, never()).save(any());
    }

    @Test
    void addCommentRejectsPrivateDesignOfOtherUser() {
        Design privateDesign = communityDesign();
        privateDesign.setVisibility(DesignVisibility.PRIVATE);
        when(designRepository.findById(50L)).thenReturn(Optional.of(privateDesign));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.addComment(50L, commentRequest("Nice work!"))
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(commentRepository, never()).save(any());
    }

    @Test
    void getCommentsForDesignReturnsComments() {
        Comment comment = new Comment(200L, user(), communityDesign(), "Nice work!",
                LocalDateTime.now(), LocalDateTime.now());
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(commentRepository.findByDesignId(50L)).thenReturn(List.of(comment));

        List<CommentResponse> responses = communityService.getCommentsForDesign(50L);

        assertEquals(1, responses.size());
        assertEquals("Nice work!", responses.get(0).getContent());
    }

    @Test
    void updateCommentByOwnerUpdatesContent() {
        Comment comment = new Comment(200L, user(), communityDesign(), "Old text",
                LocalDateTime.now(), LocalDateTime.now());
        when(commentRepository.findById(200L)).thenReturn(Optional.of(comment));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CommentResponse response = communityService.updateComment(200L, commentRequest("Updated text"));

        assertEquals("Updated text", response.getContent());
    }

    @Test
    void updateCommentByNonOwnerForbidden() {
        Comment comment = new Comment(200L, otherUser(), communityDesign(), "Alice's comment",
                LocalDateTime.now(), LocalDateTime.now());
        when(commentRepository.findById(200L)).thenReturn(Optional.of(comment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.updateComment(200L, commentRequest("Hacked text"))
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        assertEquals("You are not allowed to modify this comment", exception.getReason());
        verify(commentRepository, never()).save(any());
    }

    @Test
    void updateCommentRejectsMissingComment() {
        when(commentRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.updateComment(999L, commentRequest("Updated text"))
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Comment not found", exception.getReason());
    }

    @Test
    void deleteCommentByOwnerDeletes() {
        Comment comment = new Comment(200L, user(), communityDesign(), "Nice work!",
                LocalDateTime.now(), LocalDateTime.now());
        when(commentRepository.findById(200L)).thenReturn(Optional.of(comment));

        communityService.deleteComment(200L);

        verify(commentRepository).delete(comment);
    }

    @Test
    void deleteCommentByNonOwnerForbidden() {
        Comment comment = new Comment(200L, otherUser(), communityDesign(), "Alice's comment",
                LocalDateTime.now(), LocalDateTime.now());
        when(commentRepository.findById(200L)).thenReturn(Optional.of(comment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.deleteComment(200L)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        assertEquals("You are not allowed to modify this comment", exception.getReason());
        verify(commentRepository, never()).delete(any());
    }

    @Test
    void deleteCommentRejectsMissingComment() {
        when(commentRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.deleteComment(999L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Comment not found", exception.getReason());
    }

    @Test
    void remixDesignCopiesProductCanvasAndReferencesOriginal() {
        Design original = communityDesign();
        when(designRepository.findById(50L)).thenReturn(Optional.of(original));
        when(designRepository.save(any(Design.class))).thenAnswer(invocation -> {
            Design design = invocation.getArgument(0);
            design.setId(60L);
            design.setCreatedAt(LocalDateTime.now());
            design.setUpdatedAt(LocalDateTime.now());
            return design;
        });
        when(remixRepository.save(any(Remix.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DesignResponse response = communityService.remixDesign(50L, null);

        assertEquals(60L, response.getId());
        assertEquals("Cool Tee (Remix)", response.getName());
        assertEquals(DesignVisibility.PRIVATE, response.getVisibility());
        assertEquals("{\"objects\":[]}", response.getDesignData());
        assertEquals(1L, response.getProductId());
        assertEquals(7L, response.getUserId());
        assertEquals("john", response.getUsername());
        assertEquals(50L, response.getOriginalDesignId());

        ArgumentCaptor<Design> designCaptor = ArgumentCaptor.forClass(Design.class);
        verify(designRepository).save(designCaptor.capture());
        Design savedDesign = designCaptor.getValue();
        assertEquals(original.getProduct(), savedDesign.getProduct());
        assertEquals(original.getDesignData(), savedDesign.getDesignData());
        assertEquals(original, savedDesign.getOriginalDesign());
        assertNotSame(original, savedDesign);

        ArgumentCaptor<Remix> remixCaptor = ArgumentCaptor.forClass(Remix.class);
        verify(remixRepository).save(remixCaptor.capture());
        Remix savedRemix = remixCaptor.getValue();
        assertEquals(original, savedRemix.getOriginalDesign());
        assertEquals(savedDesign, savedRemix.getRemixedDesign());
        assertEquals(7L, savedRemix.getUser().getId());
    }

    @Test
    void remixDesignAcceptsCustomName() {
        Design original = communityDesign();
        when(designRepository.findById(50L)).thenReturn(Optional.of(original));
        when(designRepository.save(any(Design.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(remixRepository.save(any(Remix.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RemixRequest request = new RemixRequest();
        request.setName("  My Version  ");

        DesignResponse response = communityService.remixDesign(50L, request);

        assertEquals("My Version", response.getName());
    }

    @Test
    void remixDesignNeverModifiesOriginal() {
        Design original = communityDesign();
        String originalCanvas = original.getDesignData();
        when(designRepository.findById(50L)).thenReturn(Optional.of(original));
        when(designRepository.save(any(Design.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(remixRepository.save(any(Remix.class))).thenAnswer(invocation -> invocation.getArgument(0));

        communityService.remixDesign(50L, null);

        assertEquals("Cool Tee", original.getName());
        assertEquals(originalCanvas, original.getDesignData());
        assertEquals(DesignVisibility.COMMUNITY, original.getVisibility());
        assertEquals(8L, original.getUser().getId());
        verify(designRepository, never()).delete(any());
    }

    @Test
    void remixDesignRejectsPrivateDesignOfOtherUser() {
        Design privateDesign = communityDesign();
        privateDesign.setVisibility(DesignVisibility.PRIVATE);
        when(designRepository.findById(50L)).thenReturn(Optional.of(privateDesign));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.remixDesign(50L, null)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(designRepository, never()).save(any());
        verify(remixRepository, never()).save(any());
    }

    @Test
    void remixDesignRejectsOwnPrivateDesign() {
        Design ownPrivate = communityDesign();
        ownPrivate.setUser(user());
        ownPrivate.setVisibility(DesignVisibility.PRIVATE);
        when(designRepository.findById(50L)).thenReturn(Optional.of(ownPrivate));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.remixDesign(50L, null)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(designRepository, never()).save(any());
        verify(remixRepository, never()).save(any());
    }

    @Test
    void remixDesignRejectsMissingDesign() {
        when(designRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> communityService.remixDesign(99L, null)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(designRepository, never()).save(any());
        verify(remixRepository, never()).save(any());
    }

    @Test
    void getRemixesForDesignReturnsRemixes() {
        Design remixed = communityDesign();
        remixed.setId(60L);
        remixed.setName("Cool Tee (Remix)");
        remixed.setVisibility(DesignVisibility.PRIVATE);
        remixed.setUser(user());
        Remix remix = new Remix(300L, user(), communityDesign(), remixed, LocalDateTime.now());
        when(designRepository.findById(50L)).thenReturn(Optional.of(communityDesign()));
        when(remixRepository.findByOriginalDesignId(50L)).thenReturn(List.of(remix));

        List<RemixResponse> responses = communityService.getRemixesForDesign(50L);

        assertEquals(1, responses.size());
        assertEquals(60L, responses.get(0).getRemixedDesignId());
        assertEquals("Cool Tee (Remix)", responses.get(0).getRemixedDesignName());
        assertEquals(DesignVisibility.PRIVATE, responses.get(0).getRemixedDesignVisibility());
        assertEquals(50L, responses.get(0).getOriginalDesignId());
    }

    private CommentRequest commentRequest(String content) {
        CommentRequest request = new CommentRequest();
        request.setContent(content);
        return request;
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

    private Design communityDesign() {
        Design design = new Design();
        design.setId(50L);
        design.setName("Cool Tee");
        design.setDesignData("{\"objects\":[]}");
        design.setThumbnailUrl("https://img/thumb");
        design.setVisibility(DesignVisibility.COMMUNITY);
        design.setUser(otherUser());
        design.setProduct(product());
        design.setCreatedAt(LocalDateTime.now());
        design.setUpdatedAt(LocalDateTime.now());
        return design;
    }
}
