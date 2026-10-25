package com.custommarket.backend.ai;

import com.custommarket.backend.config.ImageGenProperties;
import com.custommarket.backend.exception.ImageGenProviderException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriUtils;

import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class HttpImageGenProvider implements ImageGenProvider {

    private static final int PROVIDER_RATE_LIMIT_SECONDS = 45;

    private final RestClient restClient;
    private final ImageGenProperties properties;

    HttpImageGenProvider(@Qualifier("imageGenRestClientBuilder") RestClient.Builder builder, ImageGenProperties properties) {
        this.restClient = builder.build();
        this.properties = properties;
    }

    @Override
    public boolean isAvailable() {
        return StringUtils.hasText(properties.getApiUrl());
    }

    @Override
    public GeneratedImage generateImage(String prompt, int width, int height, boolean transparentBackground) {
        String url = buildUrl(prompt, width, height, transparentBackground);
        try {
            RestClient.RequestHeadersSpec<?> request = restClient.get()
                    .uri(URI.create(url))
                    .accept(MediaType.parseMediaType("image/*"));
            if (StringUtils.hasText(properties.getApiKey())) {
                request = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey());
            }
            ResponseEntity<byte[]> response = request.retrieve().toEntity(byte[].class);
            return toGeneratedImage(url, response);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 402 || exception.getStatusCode().value() == 429) {
                throw new ImageGenProviderException(
                        "Image provider rate limit reached",
                        ImageGenFailureReason.RATE_LIMITED,
                        retryAfterSeconds(exception),
                        exception);
            }
            throw new ImageGenProviderException("Image provider request failed", exception);
        } catch (ResourceAccessException exception) {
            if (isTimeout(exception)) {
                throw new ImageGenProviderException(
                        "Image provider timed out",
                        ImageGenFailureReason.TIMEOUT,
                        PROVIDER_RATE_LIMIT_SECONDS,
                        exception);
            }
            throw new ImageGenProviderException("Image provider request failed", exception);
        } catch (IllegalArgumentException exception) {
            throw new ImageGenProviderException("Image provider request failed", exception);
        }
    }

    private String buildUrl(String prompt, int width, int height, boolean transparentBackground) {
        StringBuilder url = new StringBuilder(properties.getApiUrl());
        if (!properties.getApiUrl().endsWith("/")) {
            url.append('/');
        }
        url.append(UriUtils.encodePathSegment(prompt, StandardCharsets.UTF_8));
        url.append("?width=").append(width);
        url.append("&height=").append(height);
        url.append("&nologo=true");
        if (transparentBackground) {
            url.append("&transparent=true");
        }
        if (StringUtils.hasText(properties.getModel())) {
            url.append("&model=").append(UriUtils.encodeQueryParam(properties.getModel(), StandardCharsets.UTF_8));
        }
        return url.toString();
    }

    private GeneratedImage toGeneratedImage(String url, ResponseEntity<byte[]> response) {
        MediaType contentType = response.getHeaders().getContentType();
        if (contentType == null || !contentType.getType().equalsIgnoreCase("image")) {
            throw new ImageGenProviderException(
                    "Image provider returned a non-image response",
                    ImageGenFailureReason.INVALID_RESPONSE,
                    0,
                    null);
        }
        byte[] body = response.getBody();
        if (body == null || body.length == 0) {
            throw new ImageGenProviderException(
                    "Image provider returned an empty image",
                    ImageGenFailureReason.INVALID_RESPONSE,
                    0,
                    null);
        }
        if (body.length > properties.getMaxImageBytes()) {
            throw new ImageGenProviderException(
                    "Image provider returned an oversized image",
                    ImageGenFailureReason.INVALID_RESPONSE,
                    0,
                    null);
        }
        return new GeneratedImage(url, detectFormat(body, contentType), hasAlpha(body));
    }

    private String detectFormat(byte[] body, MediaType contentType) {
        if (isPng(body)) return "png";
        if (isJpeg(body)) return "jpeg";
        if (isWebp(body)) return "webp";
        if (isGif(body)) return "gif";
        String subtype = contentType.getSubtype();
        return subtype == null ? "unknown" : subtype.toLowerCase(Locale.ROOT);
    }

    private boolean hasAlpha(byte[] body) {
        if (isPng(body)) return pngHasAlpha(body);
        if (isWebp(body)) return webpHasAlpha(body);
        return false;
    }

    private boolean isPng(byte[] body) {
        return body.length >= 26
                && (body[0] & 0xFF) == 0x89
                && body[1] == 0x50
                && body[2] == 0x4E
                && body[3] == 0x47;
    }

    private boolean isJpeg(byte[] body) {
        return body.length >= 3 && (body[0] & 0xFF) == 0xFF && (body[1] & 0xFF) == 0xD8;
    }

    private boolean isWebp(byte[] body) {
        return body.length >= 16
                && body[0] == 'R'
                && body[1] == 'I'
                && body[2] == 'F'
                && body[3] == 'F'
                && body[8] == 'W'
                && body[9] == 'E'
                && body[10] == 'B'
                && body[11] == 'P';
    }

    private boolean isGif(byte[] body) {
        return body.length >= 6 && body[0] == 'G' && body[1] == 'I' && body[2] == 'F';
    }

    private boolean pngHasAlpha(byte[] body) {
        int colorType = body[25] & 0xFF;
        if (colorType == 4 || colorType == 6) return true;
        if (colorType != 3) return false;

        int offset = 8;
        while (offset + 12 <= body.length) {
            int length = readInt(body, offset);
            if (length < 0 || offset + 12L + length > body.length) return false;
            if (body[offset + 4] == 't' && body[offset + 5] == 'R' && body[offset + 6] == 'N' && body[offset + 7] == 'S') {
                return true;
            }
            offset += 12 + length;
        }
        return false;
    }

    private boolean webpHasAlpha(byte[] body) {
        if (body.length > 20
                && body[12] == 'V' && body[13] == 'P' && body[14] == '8' && body[15] == 'X') {
            return (body[20] & 0x10) != 0;
        }
        for (int index = 12; index + 4 <= body.length; index++) {
            if (body[index] == 'A' && body[index + 1] == 'L' && body[index + 2] == 'P' && body[index + 3] == 'H') {
                return true;
            }
        }
        return false;
    }

    private int readInt(byte[] body, int offset) {
        return ((body[offset] & 0xFF) << 24)
                | ((body[offset + 1] & 0xFF) << 16)
                | ((body[offset + 2] & 0xFF) << 8)
                | (body[offset + 3] & 0xFF);
    }

    private int retryAfterSeconds(RestClientResponseException exception) {
        String header = exception.getResponseHeaders() == null
                ? null
                : exception.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER);
        if (StringUtils.hasText(header)) {
            try {
                return Math.max(1, Integer.parseInt(header.trim()));
            } catch (NumberFormatException ignored) {
                // Fall through to the provider's documented free-tier window.
            }
        }
        return PROVIDER_RATE_LIMIT_SECONDS;
    }

    private boolean isTimeout(Throwable throwable) {
        Throwable current = throwable;
        for (int depth = 0; current != null && depth < 6; depth++) {
            if (current instanceof SocketTimeoutException || current instanceof HttpTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
