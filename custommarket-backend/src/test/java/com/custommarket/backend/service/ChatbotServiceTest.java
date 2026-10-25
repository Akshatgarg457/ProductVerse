package com.custommarket.backend.service;

import com.custommarket.backend.ai.AIProvider;
import com.custommarket.backend.dto.ChatbotMessageResponse;
import com.custommarket.backend.exception.ChatbotProviderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatbotServiceTest {

    @Mock
    private AIProvider aiProvider;

    @InjectMocks
    private ChatbotService chatbotService;

    @Test
    void handleMessageReturnsProviderReplyWhenAvailable() {
        when(aiProvider.isAvailable()).thenReturn(true);
        when(aiProvider.generateReply("How do I vote for a product?"))
                .thenReturn("Open the Marketplace page and click Vote on any active product.");

        ChatbotMessageResponse response = chatbotService.handleMessage("  How do I vote for a product?  ");

        assertThat(response.getReply())
                .isEqualTo("Open the Marketplace page and click Vote on any active product.");
        assertThat(response.isAvailable()).isTrue();
        verify(aiProvider).generateReply("How do I vote for a product?");
    }

    @Test
    void handleMessageReturnsNotConfiguredReplyWhenProviderUnavailable() {
        when(aiProvider.isAvailable()).thenReturn(false);

        ChatbotMessageResponse response = chatbotService.handleMessage("How do I reset my password?");

        assertThat(response.isAvailable()).isFalse();
        assertThat(response.getReply()).isEqualTo(ChatbotService.PROVIDER_NOT_CONFIGURED_REPLY);
        verify(aiProvider, never()).generateReply("How do I reset my password?");
    }

    @Test
    void handleMessageReturnsUnavailableReplyWhenProviderFails() {
        when(aiProvider.isAvailable()).thenReturn(true);
        when(aiProvider.generateReply("What does order status SHIPPED mean?"))
                .thenThrow(new ChatbotProviderException("AI provider request failed"));

        ChatbotMessageResponse response = chatbotService.handleMessage("What does order status SHIPPED mean?");

        assertThat(response.isAvailable()).isFalse();
        assertThat(response.getReply()).isEqualTo(ChatbotService.PROVIDER_UNAVAILABLE_REPLY);
    }
}
