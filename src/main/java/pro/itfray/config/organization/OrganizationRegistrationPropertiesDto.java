package pro.itfray.config.organization;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Organization registration configuration properties.
 *
 * @param pendingLimit maximum number of pending organization submissions allowed for registration.
 */
@Validated
@ConfigurationProperties(prefix = "organization.registration")
public record OrganizationRegistrationPropertiesDto(@Positive int pendingLimit) {}
