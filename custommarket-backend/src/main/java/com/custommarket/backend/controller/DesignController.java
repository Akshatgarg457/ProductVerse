package com.custommarket.backend.controller;

import com.custommarket.backend.dto.DesignRequest;
import com.custommarket.backend.dto.DesignResponse;
import com.custommarket.backend.dto.UpdateDesignRequest;
import com.custommarket.backend.service.DesignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/designs")
@RequiredArgsConstructor
public class DesignController {

    private final DesignService designService;

    @PostMapping
    public ResponseEntity<DesignResponse> createDesign(@Valid @RequestBody DesignRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(designService.createDesign(request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<DesignResponse>> getMyDesigns() {
        return ResponseEntity.ok(designService.getMyDesigns());
    }

    @GetMapping("/my/{id}")
    public ResponseEntity<DesignResponse> getMyDesign(@PathVariable Long id) {
        return ResponseEntity.ok(designService.getMyDesign(id));
    }

    @GetMapping("/public")
    public ResponseEntity<List<DesignResponse>> getPublicDesigns() {
        return ResponseEntity.ok(designService.getPublicDesigns());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DesignResponse> getDesignById(@PathVariable Long id) {
        return ResponseEntity.ok(designService.getDesignById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DesignResponse> updateDesign(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDesignRequest request
    ) {
        return ResponseEntity.ok(designService.updateDesign(id, request));
    }

    @PatchMapping("/{id}/publish")
    public ResponseEntity<DesignResponse> publishDesign(@PathVariable Long id) {
        return ResponseEntity.ok(designService.publishDesign(id));
    }

    @PatchMapping("/{id}/private")
    public ResponseEntity<DesignResponse> makeDesignPrivate(@PathVariable Long id) {
        return ResponseEntity.ok(designService.makeDesignPrivate(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDesign(@PathVariable Long id) {
        designService.deleteDesign(id);
        return ResponseEntity.noContent().build();
    }
}
