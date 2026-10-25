package com.custommarket.backend.service;

import com.custommarket.backend.ai.AIProvider;
import com.custommarket.backend.dto.ChatbotMessageResponse;
import com.custommarket.backend.exception.ChatbotProviderException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatbotService {

    static final String PROVIDER_NOT_CONFIGURED_REPLY =
            "The AI support assistant is not configured yet. Please try again later or contact human support.";
    static final String PROVIDER_UNAVAILABLE_REPLY =
            "The AI support assistant is temporarily unavailable. Please try again in a few minutes.";

    private final AIProvider aiProvider;

    public ChatbotMessageResponse handleMessage(String message) {
        if (!aiProvider.isAvailable()) {
            return new ChatbotMessageResponse(PROVIDER_NOT_CONFIGURED_REPLY, false);
        }
        try {
            return new ChatbotMessageResponse(aiProvider.generateReply(message.trim()), true);
        } catch (ChatbotProviderException exception) {
            return new ChatbotMessageResponse(PROVIDER_UNAVAILABLE_REPLY, false);
        }
    }
}
