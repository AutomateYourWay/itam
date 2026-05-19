package com.itam.itam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Starts the ITAM API Spring Boot application. */
@SpringBootApplication
@EnableScheduling
public class ItamApplication {

    /** Bootstraps the application context and embedded web server. */
    public static void main(String[] args) {
        SpringApplication.run(ItamApplication.class, args);
    }
}
