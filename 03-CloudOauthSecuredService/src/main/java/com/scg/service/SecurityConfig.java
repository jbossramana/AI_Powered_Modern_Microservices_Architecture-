package com.scg.service;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {


@Bean
  SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) throws Exception {
	  http
      .authorizeExchange(exchanges -> exchanges
          .pathMatchers("/resource").hasAuthority("SCOPE_resource.read")
          .anyExchange().authenticated()
      )
          
      /*. oauth2ResourceServer((oauth2ResourceServer) ->
      oauth2ResourceServer
      .jwt( )*/
      
      .oauth2ResourceServer(oauth2 -> 
      // jwt.jwtAuthenticationConverter(myCustomConverter())
      oauth2.jwt(jwtSpec -> {
          // Custom configuration can go here if needed
      })
);
return http.build();
  }
}
