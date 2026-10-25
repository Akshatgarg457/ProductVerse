package com.custommarket.backend.controller;

import com.custommarket.backend.dto.GenerateImageRequest;
import com.custommarket.backend.dto.GenerateImageResponse;
import com.custommarket.backend.service.ImageGenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai-image")
@RequiredArgsConstructor
public class ImageGenController {

    private final ImageGenService imageGenService;

    @PostMapping("/generate")
    public ResponseEntity<GenerateImageResponse> generate(@Valid @RequestBody GenerateImageRequest request) {
        return ResponseEntity.ok(imageGenService.generate(request));
    }
}
