package com.custommarket.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductVoteResponse {

    private Long id;
    private Long userId;
    private String username;
    private Long productId;
    private Long designId;
    private LocalDateTime createdAt;
}
