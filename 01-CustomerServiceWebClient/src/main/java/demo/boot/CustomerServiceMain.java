package demo.boot;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.web.reactive.function.client.WebClient;



@SpringBootApplication
@EnableDiscoveryClient
public class CustomerServiceMain {

	public static void main(String[] args) {
		SpringApplication.run(CustomerServiceMain.class, args);
	}

	@Bean
	@LoadBalanced
	WebClient.Builder webClientBuilder() {
	    return WebClient.builder();
	}
	 
}
