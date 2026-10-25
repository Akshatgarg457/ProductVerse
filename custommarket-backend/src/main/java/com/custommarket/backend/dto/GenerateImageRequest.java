package com.custommarket.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
public class GenerateImageRequest {

    @NotBlank(message = "Prompt is required")
    @Size(max = 500, message = "Prompt cannot exceed 500 characters")
    private String prompt;

    @Min(value = 64, message = "Width must be at least 64 pixels")
    @Max(value = 1024, message = "Width cannot exceed 1024 pixels")
    private Integer width;

    @Min(value = 64, message = "Height must be at least 64 pixels")
    @Max(value = 1024, message = "Height cannot exceed 1024 pixels")
    private Integer height;

    @Size(max = 40, message = "Style cannot exceed 40 characters")
    private String style;

    @Size(max = 80, message = "Product name cannot exceed 80 characters")
    private String productName;

    @Size(max = 40, message = "Placement cannot exceed 40 characters")
    private String placement;

    @Size(max = 40, message = "Composition cannot exceed 40 characters")
    private String composition;

    @Size(max = 20, message = "Background cannot exceed 20 characters")
    private String background;

    public GenerateImageRequest(String prompt, Integer width, Integer height) {
        this.prompt = prompt;
        this.width = width;
        this.height = height;
    }
}
