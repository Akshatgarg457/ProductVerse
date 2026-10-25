package com.custommarket.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "chatbot")
public class ChatbotProperties {

    private String apiKey = "";
    private String apiUrl = "";
    private String model = "";
    private int connectTimeoutSeconds = 5;
    private int readTimeoutSeconds = 30;
}
