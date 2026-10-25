package com.custommarket.backend.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RemixRequest {

    @Size(max = 150, message = "Remix name cannot exceed 150 characters")
    private String name;
}
