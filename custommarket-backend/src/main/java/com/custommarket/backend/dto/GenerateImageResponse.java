package com.custommarket.backend.dto;

import com.custommarket.backend.ai.GeneratedImage;
import com.custommarket.backend.ai.ImageGenFailureReason;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GenerateImageResponse {

    private String imageUrl;
    private boolean available;
    private String format;
    private boolean hasAlpha;
    private boolean transparentRequested;
    private String reason;
    private Integer retryAfterSeconds;

    public GenerateImageResponse(String imageUrl, boolean available) {
        this(imageUrl, available, null, false, false, null, null);
    }

    public static GenerateImageResponse success(GeneratedImage image, boolean transparentRequested) {
        return new GenerateImageResponse(
                image.imageUrl(),
                true,
                image.format(),
                image.hasAlpha(),
                transparentRequested,
                null,
                null);
    }

    public static GenerateImageResponse failure(ImageGenFailureReason reason, int retryAfterSeconds) {
        return new GenerateImageResponse(
                null,
                false,
                null,
                false,
                false,
                reason.name().toLowerCase(java.util.Locale.ROOT),
                retryAfterSeconds > 0 ? retryAfterSeconds : null);
    }
}
