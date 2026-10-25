package com.custommarket.backend.exception;

public class ChatbotProviderException extends RuntimeException {

    public ChatbotProviderException(String message) {
        super(message);
    }

    public ChatbotProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
