package com.custommarket.backend.ai;

import com.custommarket.backend.config.ImageGenProperties;
import com.custommarket.backend.exception.ImageGenProviderException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HttpImageGenProviderTest {

    private static final String PROVIDER_BASE = "https://img.example.com/prompt/";

    private MockRestServiceServer server;
    private HttpImageGenProvider provider;
    private ImageGenProperties properties;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        properties = new ImageGenProperties();
        properties.setApiUrl(PROVIDER_BASE);
        provider = new HttpImageGenProvider(builder, properties);
    }

    @Test
    void isAvailableWhenApiUrlIsConfigured() {
        assertThat(provider.isAvailable()).isTrue();

        properties.setApiUrl("");
        assertThat(new HttpImageGenProvider(RestClient.builder(), properties).isAvailable()).isFalse();
    }

    @Test
    void generateImageReturnsPublicUrlWhenProviderSendsImageBytes() {
        server.expect(requestTo(PROVIDER_BASE + "a%20red%20mug?width=256&height=256&nologo=true"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.ACCEPT, "image/*"))
                .andRespond(withSuccess(new byte[]{1, 2, 3}, MediaType.IMAGE_JPEG));

        GeneratedImage image = provider.generateImage("a red mug", 256, 256, false);

        assertThat(image.imageUrl())
                .isEqualTo(PROVIDER_BASE + "a%20red%20mug?width=256&height=256&nologo=true");
        assertThat(image.format()).isEqualTo("jpeg");
        assertThat(image.hasAlpha()).isFalse();
        server.verify();
    }

    @Test
    void generateImageEncodesSpecialCharactersInPrompt() {
        server.expect(requestTo(PROVIDER_BASE + "mug%2Fcup%20&%20saucer%3F?width=64&height=64&nologo=true"))
                .andRespond(withSuccess(new byte[]{1}, MediaType.IMAGE_PNG));

        provider.generateImage("mug/cup & saucer?", 64, 64, false);

        server.verify();
    }

    @Test
    void generateImageAppendsTransparencyRequestWhenRequested() {
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true&transparent=true"))
                .andRespond(withSuccess(new byte[]{1}, MediaType.IMAGE_JPEG));

        provider.generateImage("mug", 64, 64, true);

        server.verify();
    }

    @Test
    void generateImageAppendsModelParameterWhenConfigured() {
        properties.setModel("turbo");
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true&model=turbo"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-key"))
                .andRespond(withSuccess(new byte[]{1}, MediaType.IMAGE_JPEG));

        properties.setApiKey("test-key");
        provider.generateImage("mug", 64, 64, false);

        server.verify();
    }

    @Test
    void generateImageOmitsAuthorizationHeaderWithoutKey() {
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true"))
                .andExpect((request) -> {
                    if (request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION) != null) {
                        throw new AssertionError("Authorization header must not be sent without a key");
                    }
                })
                .andRespond(withSuccess(new byte[]{1}, MediaType.IMAGE_JPEG));

        provider.generateImage("mug", 64, 64, false);

        server.verify();
    }

    @Test
    void generateImageReportsPngAlphaWhenPresent() {
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true&transparent=true"))
                .andRespond(withSuccess(pngWithAlpha(), MediaType.IMAGE_PNG));

        GeneratedImage image = provider.generateImage("mug", 64, 64, true);

        assertThat(image.format()).isEqualTo("png");
        assertThat(image.hasAlpha()).isTrue();
    }

    @Test
    void generateImageReportsNoAlphaForJpegEvenWhenTransparencyWasRequested() {
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true&transparent=true"))
                .andRespond(withSuccess(new byte[]{(byte) 0xFF, (byte) 0xD8, 1, 2}, MediaType.IMAGE_JPEG));

        GeneratedImage image = provider.generateImage("mug", 64, 64, true);

        assertThat(image.format()).isEqualTo("jpeg");
        assertThat(image.hasAlpha()).isFalse();
    }

    @Test
    void generateImageRejectsNonImageResponse() {
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true"))
                .andRespond(withSuccess("{\"error\":\"quota exceeded\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> provider.generateImage("mug", 64, 64, false))
                .isInstanceOf(ImageGenProviderException.class)
                .hasMessage("Image provider returned a non-image response")
                .satisfies((error) -> assertThat(((ImageGenProviderException) error).getReason())
                        .isEqualTo(ImageGenFailureReason.INVALID_RESPONSE));
    }

    @Test
    void generateImageRejectsEmptyImage() {
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true"))
                .andRespond(withSuccess(new byte[0], MediaType.IMAGE_JPEG));

        assertThatThrownBy(() -> provider.generateImage("mug", 64, 64, false))
                .isInstanceOf(ImageGenProviderException.class)
                .hasMessage("Image provider returned an empty image");
    }

    @Test
    void generateImageRejectsOversizedImage() {
        properties.setMaxImageBytes(4);
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true"))
                .andRespond(withSuccess(new byte[]{1, 2, 3, 4, 5}, MediaType.IMAGE_JPEG));

        assertThatThrownBy(() -> provider.generateImage("mug", 64, 64, false))
                .isInstanceOf(ImageGenProviderException.class)
                .hasMessage("Image provider returned an oversized image");
    }

    @Test
    void generateImageWrapsProviderErrors() {
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> provider.generateImage("mug", 64, 64, false))
                .isInstanceOf(ImageGenProviderException.class)
                .hasMessage("Image provider request failed");
    }

    @Test
    void generateImageReportsRateLimitWithRetryHeader() {
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true"))
                .andRespond(withStatus(HttpStatus.PAYMENT_REQUIRED)
                        .header(HttpHeaders.RETRY_AFTER, "30")
                        .body("free limit reached"));

        assertThatThrownBy(() -> provider.generateImage("mug", 64, 64, false))
                .isInstanceOf(ImageGenProviderException.class)
                .hasMessage("Image provider rate limit reached")
                .satisfies((error) -> {
                    ImageGenProviderException providerError = (ImageGenProviderException) error;
                    assertThat(providerError.getReason()).isEqualTo(ImageGenFailureReason.RATE_LIMITED);
                    assertThat(providerError.getRetryAfterSeconds()).isEqualTo(30);
                });
    }

    @Test
    void generateImageWrapsTimeouts() {
        server.expect(requestTo(PROVIDER_BASE + "mug?width=64&height=64&nologo=true"))
                .andRespond(withException(new SocketTimeoutException("read timed out")));

        assertThatThrownBy(() -> provider.generateImage("mug", 64, 64, false))
                .isInstanceOf(ImageGenProviderException.class)
                .hasMessage("Image provider timed out")
                .satisfies((error) -> assertThat(((ImageGenProviderException) error).getReason())
                        .isEqualTo(ImageGenFailureReason.TIMEOUT));
    }

    private byte[] pngWithAlpha() {
        byte[] png = new byte[33];
        png[0] = (byte) 0x89;
        png[1] = 0x50;
        png[2] = 0x4E;
        png[3] = 0x47;
        png[24] = 8;
        png[25] = 6;
        return png;
    }
}
