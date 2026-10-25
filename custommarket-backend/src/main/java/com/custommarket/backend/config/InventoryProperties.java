package com.custommarket.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "inventory")
public class InventoryProperties {

    private int reservationTimeoutMinutes = 15;
}
