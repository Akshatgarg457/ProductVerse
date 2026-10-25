package com.custommarket.backend.dto;

import com.custommarket.backend.model.DesignVisibility;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DesignResponse {

    private Long id;
    private String name;
    private String designData;
    private String thumbnailUrl;
    private DesignVisibility visibility;
    private Long userId;
    private String username;
    private Long productId;
    private String productName;
    private Long originalDesignId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
