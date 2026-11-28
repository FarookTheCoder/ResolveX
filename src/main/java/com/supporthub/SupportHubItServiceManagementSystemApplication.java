package com.supporthub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SupportHubItServiceManagementSystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(SupportHubItServiceManagementSystemApplication.class, args);
	}

}
