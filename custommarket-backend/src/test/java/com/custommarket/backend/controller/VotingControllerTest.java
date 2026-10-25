package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.ProductVoteResponse;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.VotingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = VotingController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class VotingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VotingService votingService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void voteForProductWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/products/1/votes"))
                .andExpect(status().isUnauthorized());

        verify(votingService, never()).voteForProduct(1L);
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void voteForProductAsRegularUserReturnsCreated() throws Exception {
        when(votingService.voteForProduct(1L)).thenReturn(sampleVote(300L, 1L, null));

        mockMvc.perform(post("/api/products/1/votes"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(300))
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.username").value("john"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void voteForProductDuplicateReturnsConflict() throws Exception {
        when(votingService.voteForProduct(1L)).thenThrow(
                new ResponseStatusException(HttpStatus.CONFLICT, "Product already voted"));

        mockMvc.perform(post("/api/products/1/votes"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Product already voted"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void voteForInactiveProductReturnsBadRequest() throws Exception {
        when(votingService.voteForProduct(1L)).thenThrow(
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product is not active"));

        mockMvc.perform(post("/api/products/1/votes"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Product is not active"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void removeProductVoteReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/products/1/votes"))
                .andExpect(status().isNoContent());

        verify(votingService).removeProductVote(1L);
    }

    @Test
    void removeProductVoteWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/products/1/votes"))
                .andExpect(status().isUnauthorized());

        verify(votingService, never()).removeProductVote(1L);
    }

    @Test
    void getProductVoteCountIsPublic() throws Exception {
        when(votingService.getProductVoteCount(1L)).thenReturn(42L);

        mockMvc.perform(get("/api/products/1/votes/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(42));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void voteForDesignReturnsCreated() throws Exception {
        when(votingService.voteForDesign(50L)).thenReturn(sampleVote(301L, null, 50L));

        mockMvc.perform(post("/api/designs/50/votes"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(301))
                .andExpect(jsonPath("$.designId").value(50));
    }

    @Test
    void voteForDesignWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/designs/50/votes"))
                .andExpect(status().isUnauthorized());

        verify(votingService, never()).voteForDesign(50L);
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void voteForPrivateDesignReturnsNotFound() throws Exception {
        when(votingService.voteForDesign(50L)).thenThrow(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found"));

        mockMvc.perform(post("/api/designs/50/votes"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Design not found"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void removeDesignVoteReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/designs/50/votes"))
                .andExpect(status().isNoContent());

        verify(votingService).removeDesignVote(50L);
    }

    @Test
    void getDesignVoteCountWithoutAuthReturnsUnauthorized() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required"))
                .when(votingService).getDesignVoteCount(50L);

        mockMvc.perform(get("/api/designs/50/votes/count"))
                .andExpect(status().isUnauthorized());
    }

    private ProductVoteResponse sampleVote(Long id, Long productId, Long designId) {
        return new ProductVoteResponse(id, 7L, "john", productId, designId, LocalDateTime.now());
    }
}
