package io.skillia.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@ConditionalOnProperty(
    name = "app.jpa-auditing.enabled",
    havingValue = "true",
    matchIfMissing = true // Enabled unless explicitly deactivated
)
@EnableJpaAuditing
public class JpaAuditingConfiguration {
}