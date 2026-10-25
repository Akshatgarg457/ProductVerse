package com.custommarket.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CustommarketBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(CustommarketBackendApplication.class, args);
	}

}
