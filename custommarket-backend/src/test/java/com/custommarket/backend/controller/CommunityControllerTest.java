package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.CommentResponse;
import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.LikeResponse;
import com.custommarket.backend.dto.RemixResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.CommunityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CommunityController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class CommunityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommunityService communityService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void likeDesignWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/designs/50/likes"))
                .andExpect(status().isUnauthorized());

        verify(communityService, never()).likeDesign(50L);
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void likeDesignReturnsCreated() throws Exception {
        when(communityService.likeDesign(50L)).thenReturn(sampleLike());

        mockMvc.perform(post("/api/designs/50/likes"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.designId").value(50))
                .andExpect(jsonPath("$.username").value("john"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void likeDuplicateDesignReturnsConflict() throws Exception {
        when(communityService.likeDesign(50L)).thenThrow(
                new ResponseStatusException(HttpStatus.CONFLICT, "Design already liked"));

        mockMvc.perform(post("/api/designs/50/likes"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Design already liked"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void unlikeDesignReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/designs/50/likes"))
                .andExpect(status().isNoContent());

        verify(communityService).unlikeDesign(50L);
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void unlikeMissingLikeReturnsNotFound() throws Exception {
        org.mockito.Mockito.doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Like not found"))
                .when(communityService).unlikeDesign(50L);

        mockMvc.perform(delete("/api/designs/50/likes"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Like not found"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getLikesReturnsList() throws Exception {
        when(communityService.getLikesForDesign(50L)).thenReturn(List.of(sampleLike()));

        mockMvc.perform(get("/api/designs/50/likes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("john"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getLikeCountReturnsNumber() throws Exception {
        when(communityService.getLikeCount(50L)).thenReturn(5L);

        mockMvc.perform(get("/api/designs/50/likes/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(5));
    }

    @Test
    void getCommentsWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/designs/50/comments"))
                .andExpect(status().isUnauthorized());

        verify(communityService, never()).getCommentsForDesign(50L);
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addCommentReturnsCreated() throws Exception {
        when(communityService.addComment(any(Long.class), any())).thenReturn(sampleComment());

        mockMvc.perform(post("/api/designs/50/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Nice work!"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(200))
                .andExpect(jsonPath("$.content").value("Nice work!"))
                .andExpect(jsonPath("$.username").value("john"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addCommentRejectsBlankContent() throws Exception {
        mockMvc.perform(post("/api/designs/50/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.content").value("Comment content is required"));

        verify(communityService, never()).addComment(any(Long.class), any());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void addCommentRejectsTooLongContent() throws Exception {
        mockMvc.perform(post("/api/designs/50/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + "a".repeat(1001) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.content").value("Comment content cannot exceed 1000 characters"));

        verify(communityService, never()).addComment(any(Long.class), any());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getCommentsReturnsList() throws Exception {
        when(communityService.getCommentsForDesign(50L)).thenReturn(List.of(sampleComment()));

        mockMvc.perform(get("/api/designs/50/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Nice work!"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void updateCommentReturnsUpdated() throws Exception {
        when(communityService.updateComment(any(Long.class), any())).thenReturn(sampleComment());

        mockMvc.perform(put("/api/comments/200")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Updated!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Nice work!"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void updateCommentByNonOwnerReturnsForbidden() throws Exception {
        when(communityService.updateComment(any(Long.class), any())).thenThrow(
                new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to modify this comment"));

        mockMvc.perform(put("/api/comments/200")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Updated!"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You are not allowed to modify this comment"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void updateCommentRejectsBlankContent() throws Exception {
        mockMvc.perform(put("/api/comments/200")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.content").value("Comment content is required"));

        verify(communityService, never()).updateComment(any(Long.class), any());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void deleteCommentReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/comments/200"))
                .andExpect(status().isNoContent());

        verify(communityService).deleteComment(200L);
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void remixDesignReturnsCreated() throws Exception {
        when(communityService.remixDesign(any(Long.class), any())).thenReturn(sampleRemixedDesign());

        mockMvc.perform(post("/api/designs/50/remix")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"My Remix"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(60))
                .andExpect(jsonPath("$.name").value("Cool Tee (Remix)"))
                .andExpect(jsonPath("$.visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.originalDesignId").value(50));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void remixDesignWithoutBodyReturnsCreated() throws Exception {
        when(communityService.remixDesign(any(Long.class), any())).thenReturn(sampleRemixedDesign());

        mockMvc.perform(post("/api/designs/50/remix"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalDesignId").value(50));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void remixPrivateDesignReturnsNotFound() throws Exception {
        when(communityService.remixDesign(any(Long.class), any())).thenThrow(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found"));

        mockMvc.perform(post("/api/designs/50/remix"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Design not found"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getRemixesReturnsList() throws Exception {
        when(communityService.getRemixesForDesign(50L)).thenReturn(List.of(sampleRemix()));

        mockMvc.perform(get("/api/designs/50/remixes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].remixedDesignId").value(60))
                .andExpect(jsonPath("$[0].remixedDesignName").value("Cool Tee (Remix)"))
                .andExpect(jsonPath("$[0].remixedDesignVisibility").value("PRIVATE"));
    }

    private LikeResponse sampleLike() {
        return new LikeResponse(100L, 50L, 7L, "john", LocalDateTime.now());
    }

    private CommentResponse sampleComment() {
        return new CommentResponse(200L, 50L, 7L, "john", "Nice work!",
                LocalDateTime.now(), LocalDateTime.now());
    }

    private DesignResponse sampleRemixedDesign() {
        return new DesignResponse(60L, "Cool Tee (Remix)", "{\"objects\":[]}", "https://img/thumb",
                DesignVisibility.PRIVATE, 7L, "john", 1L, "Classic Tee", 50L,
                LocalDateTime.now(), LocalDateTime.now());
    }

    private RemixResponse sampleRemix() {
        return new RemixResponse(300L, 7L, "john", 50L, 60L, "Cool Tee (Remix)",
                DesignVisibility.PRIVATE, LocalDateTime.now());
    }
}
