package com.custommarket.backend.controller;

import com.custommarket.backend.dto.CommentRequest;
import com.custommarket.backend.dto.CommentResponse;
import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.LikeResponse;
import com.custommarket.backend.dto.RemixRequest;
import com.custommarket.backend.dto.RemixResponse;
import com.custommarket.backend.service.CommunityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CommunityController {

    private final CommunityService communityService;

    @PostMapping("/api/designs/{designId}/likes")
    public ResponseEntity<LikeResponse> likeDesign(@PathVariable Long designId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(communityService.likeDesign(designId));
    }

    @DeleteMapping("/api/designs/{designId}/likes")
    public ResponseEntity<Void> unlikeDesign(@PathVariable Long designId) {
        communityService.unlikeDesign(designId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/designs/{designId}/likes")
    public ResponseEntity<List<LikeResponse>> getLikesForDesign(@PathVariable Long designId) {
        return ResponseEntity.ok(communityService.getLikesForDesign(designId));
    }

    @GetMapping("/api/designs/{designId}/likes/count")
    public ResponseEntity<Long> getLikeCount(@PathVariable Long designId) {
        return ResponseEntity.ok(communityService.getLikeCount(designId));
    }

    @PostMapping("/api/designs/{designId}/comments")
    public ResponseEntity<CommentResponse> addComment(@PathVariable Long designId,
                                                      @Valid @RequestBody CommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(communityService.addComment(designId, request));
    }

    @GetMapping("/api/designs/{designId}/comments")
    public ResponseEntity<List<CommentResponse>> getCommentsForDesign(@PathVariable Long designId) {
        return ResponseEntity.ok(communityService.getCommentsForDesign(designId));
    }

    @PutMapping("/api/comments/{commentId}")
    public ResponseEntity<CommentResponse> updateComment(@PathVariable Long commentId,
                                                         @Valid @RequestBody CommentRequest request) {
        return ResponseEntity.ok(communityService.updateComment(commentId, request));
    }

    @DeleteMapping("/api/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable Long commentId) {
        communityService.deleteComment(commentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/designs/{designId}/remix")
    public ResponseEntity<DesignResponse> remixDesign(@PathVariable Long designId,
                                                      @Valid @RequestBody(required = false) RemixRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(communityService.remixDesign(designId, request));
    }

    @GetMapping("/api/designs/{designId}/remixes")
    public ResponseEntity<List<RemixResponse>> getRemixesForDesign(@PathVariable Long designId) {
        return ResponseEntity.ok(communityService.getRemixesForDesign(designId));
    }
}
