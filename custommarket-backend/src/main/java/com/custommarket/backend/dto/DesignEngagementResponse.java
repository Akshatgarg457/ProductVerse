package com.custommarket.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DesignEngagementResponse {

    private Long designId;
    private String designName;
    private Long creatorId;
    private String creatorUsername;
    private long likeCount;
    private long commentCount;
    private long remixCount;
}
