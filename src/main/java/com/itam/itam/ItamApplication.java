package com.itam.itam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;

@SpringBootApplication
@RestController
public class ItamApplication {

	public static void main(String[] args) {
		SpringApplication.run(ItamApplication.class, args);
	}

	@GetMapping("/")
    public String home() {
        return "Spring Boot is working 🚀";
       }

}
