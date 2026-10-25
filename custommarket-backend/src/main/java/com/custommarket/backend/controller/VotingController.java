package com.custommarket.backend.controller;

import com.custommarket.backend.dto.ProductVoteResponse;
import com.custommarket.backend.service.VotingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class VotingController {

    private final VotingService votingService;

    @PostMapping("/api/products/{productId}/votes")
    public ResponseEntity<ProductVoteResponse> voteForProduct(@PathVariable Long productId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(votingService.voteForProduct(productId));
    }

    @DeleteMapping("/api/products/{productId}/votes")
    public ResponseEntity<Void> removeProductVote(@PathVariable Long productId) {
        votingService.removeProductVote(productId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/products/{productId}/votes/count")
    public ResponseEntity<Long> getProductVoteCount(@PathVariable Long productId) {
        return ResponseEntity.ok(votingService.getProductVoteCount(productId));
    }

    @PostMapping("/api/designs/{designId}/votes")
    public ResponseEntity<ProductVoteResponse> voteForDesign(@PathVariable Long designId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(votingService.voteForDesign(designId));
    }

    @DeleteMapping("/api/designs/{designId}/votes")
    public ResponseEntity<Void> removeDesignVote(@PathVariable Long designId) {
        votingService.removeDesignVote(designId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/designs/{designId}/votes/count")
    public ResponseEntity<Long> getDesignVoteCount(@PathVariable Long designId) {
        return ResponseEntity.ok(votingService.getDesignVoteCount(designId));
    }
}
