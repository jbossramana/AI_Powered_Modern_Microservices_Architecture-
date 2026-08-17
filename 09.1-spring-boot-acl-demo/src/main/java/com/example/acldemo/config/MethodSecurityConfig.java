package com.example.acldemo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@Configuration
@EnableMethodSecurity(prePostEnabled = true)
public class MethodSecurityConfig {
    // The MethodSecurityExpressionHandler bean defined in AclConfig is
    // automatically picked up and wired into @PreAuthorize / @PostAuthorize /
    // @PostFilter processing, enabling hasPermission(...) expressions.
}
