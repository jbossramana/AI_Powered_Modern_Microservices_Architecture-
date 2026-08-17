package com.example.savings.fraud;



import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

@Configuration
public class FraudModelConfig {

    @Value("${fraud.model-path}")
    private String modelPath;

    @Bean
    public FraudModel fraudModel(ResourceLoader resourceLoader) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        Resource resource = resourceLoader.getResource(modelPath);
        try (var inputStream = resource.getInputStream()) {
            return objectMapper.readValue(inputStream, FraudModel.class);
        }
    }
}
