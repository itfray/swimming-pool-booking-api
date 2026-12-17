package pro.itfray.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Configures the UTC clock used for persisted timestamps. */
@Configuration
public class ClockConfig {

  /**
   * Provides the system UTC clock.
   *
   * @return UTC clock
   */
  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }
}
