package com.example.savings;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class Step7Application {

    public static void main(String[] args) {
        SpringApplication.run(Step7Application.class, args);
    }
}
