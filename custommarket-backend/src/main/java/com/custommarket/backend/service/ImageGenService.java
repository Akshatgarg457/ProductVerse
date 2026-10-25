package com.custommarket.backend.service;

import com.custommarket.backend.ai.GeneratedImage;
import com.custommarket.backend.ai.ImageGenFailureReason;
import com.custommarket.backend.ai.ImageGenProvider;
import com.custommarket.backend.ai.ImagePromptComposer;
import com.custommarket.backend.dto.GenerateImageRequest;
import com.custommarket.backend.dto.GenerateImageResponse;
import com.custommarket.backend.exception.ImageGenProviderException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ImageGenService {

    static final int DEFAULT_SIZE = 1024;
    static final String PROVIDER_UNAVAILABLE_MESSAGE =
            "AI image generation is temporarily unavailable. Please try again in a few minutes.";

    private final ImageGenProvider imageGenProvider;

    public GenerateImageResponse generate(GenerateImageRequest request) {
        if (!imageGenProvider.isAvailable()) {
            return GenerateImageResponse.failure(ImageGenFailureReason.UNAVAILABLE, 0);
        }

        int targetWidth = request.getWidth() != null ? request.getWidth() : DEFAULT_SIZE;
        int targetHeight = request.getHeight() != null ? request.getHeight() : DEFAULT_SIZE;
        boolean transparentRequested = "transparent".equalsIgnoreCase(request.getBackground());
        String prompt = ImagePromptComposer.compose(request);

        try {
            GeneratedImage image = imageGenProvider.generateImage(
                    prompt, targetWidth, targetHeight, transparentRequested);
            return GenerateImageResponse.success(image, transparentRequested);
        } catch (ImageGenProviderException exception) {
            return GenerateImageResponse.failure(exception.getReason(), exception.getRetryAfterSeconds());
        }
    }

    public GenerateImageResponse generate(String prompt, Integer width, Integer height) {
        return generate(new GenerateImageRequest(prompt, width, height));
    }
}
