package com.custommarket.backend.ai;

public interface ImageGenProvider {

    boolean isAvailable();

    GeneratedImage generateImage(String prompt, int width, int height, boolean transparentBackground);
}
