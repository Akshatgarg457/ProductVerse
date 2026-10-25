package com.custommarket.backend.service;

import com.custommarket.backend.ai.GeneratedImage;
import com.custommarket.backend.ai.ImageGenFailureReason;
import com.custommarket.backend.ai.ImageGenProvider;
import com.custommarket.backend.dto.GenerateImageRequest;
import com.custommarket.backend.dto.GenerateImageResponse;
import com.custommarket.backend.exception.ImageGenProviderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageGenServiceTest {

    @Mock
    private ImageGenProvider imageGenProvider;

    @InjectMocks
    private ImageGenService imageGenService;

    @Test
    void unavailableProviderReturnsControlledResponse() {
        when(imageGenProvider.isAvailable()).thenReturn(false);

        GenerateImageResponse response = imageGenService.generate("a red mug", 256, 256);

        assertThat(response.isAvailable()).isFalse();
        assertThat(response.getImageUrl()).isNull();
        assertThat(response.getReason()).isEqualTo("unavailable");
        verify(imageGenProvider, never()).generateImage(anyString(), anyInt(), anyInt(), anyBoolean());
    }

    @Test
    void generateReturnsProviderImageDetails() {
        when(imageGenProvider.isAvailable()).thenReturn(true);
        when(imageGenProvider.generateImage(anyString(), eq(256), eq(256), eq(false)))
                .thenReturn(new GeneratedImage("https://img.example.com/a%20red%20mug", "jpeg", false));

        GenerateImageResponse response = imageGenService.generate("  a red mug  ", 256, 256);

        assertThat(response.isAvailable()).isTrue();
        assertThat(response.getImageUrl()).isEqualTo("https://img.example.com/a%20red%20mug");
        assertThat(response.getFormat()).isEqualTo("jpeg");
        assertThat(response.isHasAlpha()).isFalse();
        assertThat(response.isTransparentRequested()).isFalse();
        assertThat(response.getReason()).isNull();
        verify(imageGenProvider).generateImage(anyString(), eq(256), eq(256), eq(false));
    }

    @Test
    void generateSendsStructuredDesignContextToProvider() {
        when(imageGenProvider.isAvailable()).thenReturn(true);
        when(imageGenProvider.generateImage(anyString(), eq(768), eq(768), eq(true)))
                .thenReturn(new GeneratedImage("https://img.example.com/hero", "png", true));

        GenerateImageRequest request = new GenerateImageRequest();
        request.setPrompt("a Goku-inspired anime hero");
        request.setWidth(768);
        request.setHeight(768);
        request.setStyle("anime");
        request.setProductName("Oversized heavyweight tee");
        request.setPlacement("back");
        request.setComposition("full");
        request.setBackground("transparent");

        GenerateImageResponse response = imageGenService.generate(request);

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(imageGenProvider).generateImage(promptCaptor.capture(), eq(768), eq(768), eq(true));
        assertThat(promptCaptor.getValue())
                .contains("Oversized heavyweight tee large back print")
                .contains("a Goku-inspired anime hero")
                .contains("anime-inspired graphic illustration")
                .contains("no apparel mockup");
        assertThat(response.isAvailable()).isTrue();
        assertThat(response.isTransparentRequested()).isTrue();
        assertThat(response.isHasAlpha()).isTrue();
        assertThat(response.getFormat()).isEqualTo("png");
    }

    @Test
    void generateDefaultsToSquareSizeWhenDimensionsMissing() {
        when(imageGenProvider.isAvailable()).thenReturn(true);
        when(imageGenProvider.generateImage(anyString(), eq(1024), eq(1024), eq(false)))
                .thenReturn(new GeneratedImage("https://img.example.com/mug", "jpeg", false));

        GenerateImageResponse response = imageGenService.generate("mug", null, null);

        assertThat(response.isAvailable()).isTrue();
        verify(imageGenProvider).generateImage(anyString(), eq(1024), eq(1024), eq(false));
    }

    @Test
    void providerFailureReturnsControlledResponse() {
        when(imageGenProvider.isAvailable()).thenReturn(true);
        when(imageGenProvider.generateImage(anyString(), eq(64), eq(64), eq(false)))
                .thenThrow(new ImageGenProviderException("Image provider request failed"));

        GenerateImageResponse response = imageGenService.generate("mug", 64, 64);

        assertThat(response.isAvailable()).isFalse();
        assertThat(response.getImageUrl()).isNull();
        assertThat(response.getReason()).isEqualTo("provider_error");
    }

    @Test
    void rateLimitFailureCarriesRetryTiming() {
        when(imageGenProvider.isAvailable()).thenReturn(true);
        when(imageGenProvider.generateImage(anyString(), anyInt(), anyInt(), anyBoolean()))
                .thenThrow(new ImageGenProviderException(
                        "Image provider rate limit reached",
                        ImageGenFailureReason.RATE_LIMITED,
                        45,
                        null));

        GenerateImageResponse response = imageGenService.generate("mug", 512, 512);

        assertThat(response.isAvailable()).isFalse();
        assertThat(response.getReason()).isEqualTo("rate_limited");
        assertThat(response.getRetryAfterSeconds()).isEqualTo(45);
    }

    @Test
    void timeoutFailureIsReportedSeparately() {
        when(imageGenProvider.isAvailable()).thenReturn(true);
        when(imageGenProvider.generateImage(anyString(), anyInt(), anyInt(), anyBoolean()))
                .thenThrow(new ImageGenProviderException(
                        "Image provider timed out",
                        ImageGenFailureReason.TIMEOUT,
                        45,
                        null));

        GenerateImageResponse response = imageGenService.generate("mug", 512, 512);

        assertThat(response.isAvailable()).isFalse();
        assertThat(response.getReason()).isEqualTo("timeout");
        assertThat(response.getRetryAfterSeconds()).isEqualTo(45);
    }
}
