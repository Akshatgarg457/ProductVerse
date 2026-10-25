package com.custommarket.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChatbotMessageRequest {

    @NotBlank(message = "Message must not be empty")
    @Size(max = 1000, message = "Message must not exceed 1000 characters")
    private String message;
}
