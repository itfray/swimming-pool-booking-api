package pro.itfray.config.organization;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provides organization configuration beans. */
@RequiredArgsConstructor
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(OrganizationRegistrationPropertiesDto.class)
public class OrganizationConfig {

  private final OrganizationRegistrationPropertiesDto registrationProperties;

  @Bean
  int pendingRegistrationLimit() {
    return registrationProperties.pendingLimit();
  }
}
