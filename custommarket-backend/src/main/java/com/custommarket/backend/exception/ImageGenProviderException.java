package com.custommarket.backend.exception;

import com.custommarket.backend.ai.ImageGenFailureReason;

public class ImageGenProviderException extends RuntimeException {

    private final ImageGenFailureReason reason;
    private final int retryAfterSeconds;

    public ImageGenProviderException(String message) {
        this(message, ImageGenFailureReason.PROVIDER_ERROR, 0, null);
    }

    public ImageGenProviderException(String message, Throwable cause) {
        this(message, ImageGenFailureReason.PROVIDER_ERROR, 0, cause);
    }

    public ImageGenProviderException(
            String message,
            ImageGenFailureReason reason,
            int retryAfterSeconds,
            Throwable cause
    ) {
        super(message, cause);
        this.reason = reason;
        this.retryAfterSeconds = Math.max(0, retryAfterSeconds);
    }

    public ImageGenFailureReason getReason() {
        return reason;
    }

    public int getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
