package com.example.acldemo.config;

import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;
import org.springframework.security.acls.AclPermissionEvaluator;
import org.springframework.security.acls.domain.AclAuthorizationStrategy;
import org.springframework.security.acls.domain.AclAuthorizationStrategyImpl;
import org.springframework.security.acls.domain.ConsoleAuditLogger;
import org.springframework.security.acls.domain.DefaultPermissionGrantingStrategy;
import org.springframework.security.acls.domain.SpringCacheBasedAclCache;
import org.springframework.security.acls.jdbc.BasicLookupStrategy;
import org.springframework.security.acls.jdbc.JdbcMutableAclService;
import org.springframework.security.acls.jdbc.LookupStrategy;
import org.springframework.security.acls.model.AclCache;
import org.springframework.security.acls.model.PermissionGrantingStrategy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.example.acldemo.acl.CustomJdbcMutableAclService;

import javax.sql.DataSource;

/**
 * Wires up Spring Security ACL: object-level (per-Document) permissions
 * backed by the acl_sid / acl_class / acl_object_identity / acl_entry
 * tables defined in schema-acl.sql.
 */
@Configuration
public class AclConfig {

    private final DataSource dataSource;

    public AclConfig(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Bean
    public AclAuthorizationStrategy aclAuthorizationStrategy() {
        // Only users with ROLE_ADMIN may change ACL ownership/auditing/general settings.
        return new AclAuthorizationStrategyImpl(
                new SimpleGrantedAuthority("ROLE_ADMIN"),
                new SimpleGrantedAuthority("ROLE_ADMIN"),
                new SimpleGrantedAuthority("ROLE_ADMIN")
        );
    }

    @Bean
    public PermissionGrantingStrategy permissionGrantingStrategy() {
        return new DefaultPermissionGrantingStrategy(new ConsoleAuditLogger());
    }

    @Bean
    public AclCache aclCache() {
        return new SpringCacheBasedAclCache(
                new ConcurrentMapCache("aclCache"),
                permissionGrantingStrategy(),
                aclAuthorizationStrategy()
        );
    }

    @Bean
    public LookupStrategy lookupStrategy() {
        return new BasicLookupStrategy(
                dataSource,
                aclCache(),
                aclAuthorizationStrategy(),
                permissionGrantingStrategy()
        );
    }

    @Bean
    public JdbcMutableAclService aclService() {
        // Use the custom implementation which uses JDBC generated keys
        CustomJdbcMutableAclService service = new CustomJdbcMutableAclService(dataSource, lookupStrategy(), aclCache());
        // No need to set DB-specific identity queries; the custom service uses JDBC getGeneratedKeys
        return service;
    }

    /**
     * Hooks the ACL-aware PermissionEvaluator into @PreAuthorize/@PostAuthorize/@PostFilter
     * SpEL expressions such as hasPermission(...), used throughout DocumentService.
     */
    @Bean
    public MethodSecurityExpressionHandler methodSecurityExpressionHandler() {
        DefaultMethodSecurityExpressionHandler handler = new DefaultMethodSecurityExpressionHandler();
        handler.setPermissionEvaluator(new AclPermissionEvaluator(aclService()));
        return handler;
    }
}