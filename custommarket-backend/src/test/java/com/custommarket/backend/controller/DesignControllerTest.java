package com.custommarket.backend.controller;

import com.custommarket.backend.config.SecurityConfig;
import com.custommarket.backend.dto.DesignRequest;
import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.UpdateDesignRequest;
import com.custommarket.backend.exception.GlobalExceptionHandler;
import com.custommarket.backend.model.DesignVisibility;
import com.custommarket.backend.security.CustomUserDetailsService;
import com.custommarket.backend.security.JwtAuthenticationFilter;
import com.custommarket.backend.security.JwtService;
import com.custommarket.backend.service.DesignService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DesignController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class DesignControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DesignService designService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void createDesignWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/designs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validDesignJson()))
                .andExpect(status().isUnauthorized());

        verify(designService, never()).createDesign(any());
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void createDesignReturnsCreated() throws Exception {
        when(designService.createDesign(any(DesignRequest.class))).thenReturn(sampleDesign());

        mockMvc.perform(post("/api/designs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validDesignJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.visibility").value("PRIVATE"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void createDesignRejectsBlankName() throws Exception {
        mockMvc.perform(post("/api/designs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"  ","productId":1,"designData":"{}"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").value("Design name is required"));

        verify(designService, never()).createDesign(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void createDesignRejectsMissingProduct() throws Exception {
        mockMvc.perform(post("/api/designs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"My Design","designData":"{}"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.productId").value("Product is required"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void createDesignRejectsBlankDesignData() throws Exception {
        mockMvc.perform(post("/api/designs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"My Design","productId":1,"designData":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.designData").value("Design data is required"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getMyDesignsReturnsList() throws Exception {
        when(designService.getMyDesigns()).thenReturn(List.of(sampleDesign()));

        mockMvc.perform(get("/api/designs/my"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("My Tee Design"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getMyDesignByIdReturnsDesign() throws Exception {
        when(designService.getMyDesign(50L)).thenReturn(sampleDesign());

        mockMvc.perform(get("/api/designs/my/50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("john"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getPublicDesignsReturnsList() throws Exception {
        DesignResponse communityDesign = sampleDesign();
        communityDesign.setVisibility(DesignVisibility.COMMUNITY);
        when(designService.getPublicDesigns()).thenReturn(List.of(communityDesign));

        mockMvc.perform(get("/api/designs/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].visibility").value("COMMUNITY"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void getDesignByIdReturnsDesign() throws Exception {
        when(designService.getDesignById(50L)).thenReturn(sampleDesign());

        mockMvc.perform(get("/api/designs/50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(50));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void getDesignByIdHidesPrivateDesignsOfOthers() throws Exception {
        when(designService.getDesignById(50L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Design not found"));

        mockMvc.perform(get("/api/designs/50"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Design not found"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void updateDesignReturnsOk() throws Exception {
        when(designService.updateDesign(eq(50L), any(UpdateDesignRequest.class))).thenReturn(sampleDesign());

        mockMvc.perform(put("/api/designs/50")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"My Tee Design","designData":"{\\"objects\\":[]}","thumbnailUrl":"https://img/thumb"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("My Tee Design"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void updateDesignByNonOwnerReturnsForbidden() throws Exception {
        when(designService.updateDesign(eq(50L), any(UpdateDesignRequest.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to modify this design"));

        mockMvc.perform(put("/api/designs/50")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validDesignJson()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You are not allowed to modify this design"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void publishDesignReturnsCommunityVisibility() throws Exception {
        DesignResponse published = sampleDesign();
        published.setVisibility(DesignVisibility.COMMUNITY);
        when(designService.publishDesign(50L)).thenReturn(published);

        mockMvc.perform(patch("/api/designs/50/publish"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visibility").value("COMMUNITY"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void makeDesignPrivateReturnsPrivateVisibility() throws Exception {
        when(designService.makeDesignPrivate(50L)).thenReturn(sampleDesign());

        mockMvc.perform(patch("/api/designs/50/private"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visibility").value("PRIVATE"));
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void deleteDesignReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/designs/50"))
                .andExpect(status().isNoContent());

        verify(designService).deleteDesign(50L);
    }

    @Test
    @WithMockUser(username = "john", roles = "USER")
    void deleteDesignWithReferencesReturnsConflict() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT,
                "Design cannot be deleted because it has likes, comments, votes, remixes, cart items, or order records"))
                .when(designService).deleteDesign(50L);

        mockMvc.perform(delete("/api/designs/50"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Design cannot be deleted because it has likes, comments, votes, remixes, cart items, or order records"));
    }

    @Test
    void deleteDesignWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/designs/50"))
                .andExpect(status().isUnauthorized());

        verify(designService, never()).deleteDesign(50L);
    }

    private String validDesignJson() {
        return """
                {"name":"My Tee Design","productId":1,"designData":"{\\"objects\\":[]}","thumbnailUrl":"https://img/thumb"}
                """;
    }

    private DesignResponse sampleDesign() {
        return new DesignResponse(
                50L,
                "My Tee Design",
                "{\"objects\":[]}",
                "https://img/thumb",
                DesignVisibility.PRIVATE,
                7L,
                "john",
                1L,
                "Classic Tee",
                null,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }
}
