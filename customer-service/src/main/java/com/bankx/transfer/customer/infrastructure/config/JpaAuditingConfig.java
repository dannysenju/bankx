package com.bankx.transfer.customer.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.util.Optional;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware", modifyOnCreate = false)
public class JpaAuditingConfig {

    public static final String DEFAULT_AUDITOR = "admin";

    @Bean
    public AuditorAware<String> auditorAware() {
        return () -> Optional.of(DEFAULT_AUDITOR);
    }
}
