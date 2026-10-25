package com.custommarket.backend.dto;

import com.custommarket.backend.model.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private Long id;
    private String name;
    private String email;
    private String username;
    private String profileImage;
    private Role role;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

