package com.custommarket.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "image")
public class ImageGenProperties {

    private String apiUrl = "https://image.pollinations.ai/prompt/";
    private String apiKey = "";
    private String model = "";
    private int connectTimeoutSeconds = 10;
    private int readTimeoutSeconds = 90;
    private int maxImageBytes = 8 * 1024 * 1024;
}
