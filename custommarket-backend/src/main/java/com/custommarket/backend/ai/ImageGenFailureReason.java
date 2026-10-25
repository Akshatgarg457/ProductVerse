package com.custommarket.backend.ai;

public enum ImageGenFailureReason {
    UNAVAILABLE,
    RATE_LIMITED,
    TIMEOUT,
    INVALID_RESPONSE,
    PROVIDER_ERROR
}
