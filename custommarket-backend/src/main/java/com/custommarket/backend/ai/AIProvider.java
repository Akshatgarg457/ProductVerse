package com.custommarket.backend.ai;

public interface AIProvider {

    boolean isAvailable();

    String generateReply(String message);
}
