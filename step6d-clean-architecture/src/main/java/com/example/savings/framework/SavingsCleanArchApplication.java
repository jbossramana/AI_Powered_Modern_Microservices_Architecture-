package com.example.savings.framework;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Lives in the OUTERMOST ring (framework/) deliberately -- Spring Boot's
 * bootstrap class is exactly the kind of "framework detail" Clean
 * Architecture keeps away from the domain and use-case layers. Component
 * scanning from this package root picks up every layer, but nothing in
 * this class (or anything inward of it) will ever import this class back.
 */
@SpringBootApplication(scanBasePackages = "com.example.savings")
public class SavingsCleanArchApplication {

    public static void main(String[] args) {
        SpringApplication.run(SavingsCleanArchApplication.class, args);
    }
}
