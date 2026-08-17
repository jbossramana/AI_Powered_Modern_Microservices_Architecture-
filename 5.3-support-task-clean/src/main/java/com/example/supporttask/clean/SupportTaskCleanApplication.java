package com.example.supporttask.clean;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Frameworks & Drivers: the Spring Boot bootstrap class itself is a
 * framework detail and lives at the composition root, wiring the whole
 * application together at startup.
 */
@SpringBootApplication
public class SupportTaskCleanApplication {
    public static void main(String[] args) {
        SpringApplication.run(SupportTaskCleanApplication.class, args);
    }
}
