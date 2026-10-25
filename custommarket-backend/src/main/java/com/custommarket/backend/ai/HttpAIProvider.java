package com.custommarket.backend.ai;

import com.custommarket.backend.config.ChatbotProperties;
import com.custommarket.backend.exception.ChatbotProviderException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Component
public class HttpAIProvider implements AIProvider {

    static final String SYSTEM_PROMPT = """
            You are the official customer support assistant for CustomMarket, a community-driven product \
            design and customization platform with an integrated e-commerce marketplace.
            Answer only questions about using CustomMarket: account and profile navigation, product \
            categories, the product customization workflow, saving and publishing designs, community \
            visibility, likes, comments, remixes, marketplace product voting, the shopping cart, \
            checkout, order statuses (PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED), \
            payment statuses (PENDING, PAID, FAILED, REFUNDED), and general platform usage.
            You cannot access accounts, databases, orders, payments, or any other backend system. \
            You cannot place orders, change orders, process payments, issue refunds, or modify accounts.
            Never claim that an order, payment, refund, or account change has happened or will happen. \
            If the user asks about a specific order or payment, tell them to check the Orders page in \
            their account or contact human support.
            Never ask for or repeat passwords, payment card details, tokens, or other credentials.
            If a question is outside CustomMarket support topics, politely decline and redirect the user \
            to CustomMarket support topics.
            Reply concisely and helpfully.
            """;

    private final RestClient restClient;
    private final ChatbotProperties properties;

    HttpAIProvider(@Qualifier("chatbotRestClientBuilder") RestClient.Builder builder, ChatbotProperties properties) {
        this.restClient = builder.build();
        this.properties = properties;
    }

    @Override
    public boolean isAvailable() {
        return StringUtils.hasText(properties.getApiKey())
                && StringUtils.hasText(properties.getApiUrl())
                && StringUtils.hasText(properties.getModel());
    }

    @Override
    public String generateReply(String message) {
        try {
            ProviderChatResponse response = restClient.post()
                    .uri(properties.getApiUrl())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "model", properties.getModel(),
                            "messages", List.of(
                                    Map.of("role", "system", "content", SYSTEM_PROMPT),
                                    Map.of("role", "user", "content", message)),
                            "temperature", 0.3,
                            "max_tokens", 500))
                    .retrieve()
                    .body(ProviderChatResponse.class);
            return extractReply(response);
        } catch (RestClientException | IllegalArgumentException exception) {
            throw new ChatbotProviderException("AI provider request failed", exception);
        }
    }

    private String extractReply(ProviderChatResponse response) {
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new ChatbotProviderException("AI provider returned an empty response");
        }
        String content = response.choices().get(0).message().content();
        if (content == null || content.isBlank()) {
            throw new ChatbotProviderException("AI provider returned an invalid response");
        }
        return content.trim();
    }

    private record ProviderChatResponse(List<ProviderChatChoice> choices) {
    }

    private record ProviderChatChoice(ProviderChatMessage message) {
    }

    private record ProviderChatMessage(String content) {
    }
}
