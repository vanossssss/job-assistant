package com.jobassistant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class JobAssistantApplication {

	public static void main(String[] args) {
		SpringApplication.run(JobAssistantApplication.class, args);
	}

}
