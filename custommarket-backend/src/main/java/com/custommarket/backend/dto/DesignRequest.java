package com.custommarket.backend.dto;

import com.custommarket.backend.model.DesignVisibility;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DesignRequest {

    @NotBlank(message = "Design name is required")
    @Size(max = 150, message = "Design name cannot exceed 150 characters")
    private String name;

    @NotNull(message = "Product is required")
    @DecimalMin(value = "1", message = "Product id must be positive")
    private Long productId;

    @NotBlank(message = "Design data is required")
    @Size(max = 65535, message = "Design data cannot exceed 65535 characters")
    private String designData;

    @Size(max = 2048, message = "Thumbnail URL cannot exceed 2048 characters")
    private String thumbnailUrl;

    private DesignVisibility visibility;
}
