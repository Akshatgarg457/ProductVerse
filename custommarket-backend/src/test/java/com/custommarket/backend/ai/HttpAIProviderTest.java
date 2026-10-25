package com.custommarket.backend.ai;

import com.custommarket.backend.config.ChatbotProperties;
import com.custommarket.backend.exception.ChatbotProviderException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HttpAIProviderTest {

    private static final String PROVIDER_URL = "https://ai.example.com/v1/chat/completions";

    private MockRestServiceServer server;
    private HttpAIProvider provider;
    private ChatbotProperties properties;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        properties = new ChatbotProperties();
        properties.setApiKey("test-key");
        properties.setApiUrl(PROVIDER_URL);
        properties.setModel("test-model");
        provider = new HttpAIProvider(builder, properties);
    }

    @Test
    void isAvailableOnlyWhenAllPropertiesAreConfigured() {
        assertThat(new HttpAIProvider(RestClient.builder(), new ChatbotProperties()).isAvailable()).isFalse();

        properties.setApiKey("");
        assertThat(provider.isAvailable()).isFalse();

        properties.setApiKey("test-key");
        properties.setModel("");
        assertThat(provider.isAvailable()).isFalse();

        properties.setModel("test-model");
        assertThat(provider.isAvailable()).isTrue();
    }

    @Test
    void generateReplyParsesAssistantContentFromProviderResponse() {
        server.expect(requestTo(PROVIDER_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-key"))
                .andExpect(header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"role":"assistant","content":"Go to your profile page and edit your username."}}]}
                        """, MediaType.APPLICATION_JSON));

        String reply = provider.generateReply("How do I change my username?");

        assertThat(reply).isEqualTo("Go to your profile page and edit your username.");
        server.verify();
    }

    @Test
    void generateReplySendsSystemPromptAndUserMessage() {
        server.expect(requestTo(PROVIDER_URL))
                .andExpect(content().string(containsString("CustomMarket")))
                .andExpect(content().string(containsString("How do I remix a design?")))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"Open the design and click Remix."}}]}
                        """, MediaType.APPLICATION_JSON));

        provider.generateReply("How do I remix a design?");

        server.verify();
    }

    @Test
    void generateReplyWrapsProviderHttpErrors() {
        server.expect(requestTo(PROVIDER_URL))
                .andRespond(withServerError());

        assertThatThrownBy(() -> provider.generateReply("How do I checkout?"))
                .isInstanceOf(ChatbotProviderException.class);
    }

    @Test
    void generateReplyWrapsProviderTimeouts() {
        server.expect(requestTo(PROVIDER_URL))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertThatThrownBy(() -> provider.generateReply("How do I checkout?"))
                .isInstanceOf(ChatbotProviderException.class);
    }

    @Test
    void generateReplyRejectsMalformedProviderResponse() {
        server.expect(requestTo(PROVIDER_URL))
                .andRespond(withSuccess("not valid json", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> provider.generateReply("How do I checkout?"))
                .isInstanceOf(ChatbotProviderException.class);
    }

    @Test
    void generateReplyRejectsResponseWithoutChoices() {
        server.expect(requestTo(PROVIDER_URL))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> provider.generateReply("How do I checkout?"))
                .isInstanceOf(ChatbotProviderException.class)
                .hasMessageContaining("empty response");
    }
}
