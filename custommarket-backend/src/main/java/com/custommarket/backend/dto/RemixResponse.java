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
public class RemixResponse {

    private Long id;
    private Long userId;
    private String username;
    private Long originalDesignId;
    private Long remixedDesignId;
    private String remixedDesignName;
    private DesignVisibility remixedDesignVisibility;
    private LocalDateTime createdAt;
}
