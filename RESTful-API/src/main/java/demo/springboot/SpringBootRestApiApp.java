package demo.springboot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;



@SpringBootApplication   //@ComponentScan, @Configuration, @EnableAutoConfiguration
public class SpringBootRestApiApp {

	public static void main(String[] args) {
		SpringApplication.run(SpringBootRestApiApp.class, args);
	}
	
	
	/* @Bean public Sampler defaultSampler() { return Sampler.ALWAYS_SAMPLE; } */
	 
	@Bean
	public RestTemplate restTemplate() {

	    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
	    factory.setConnectTimeout(5000);
	    factory.setReadTimeout(5000);

	    return new RestTemplate(factory);
	}
	
}
