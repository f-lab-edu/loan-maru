package me.ngyu.loanmaru.common.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 오늘 날짜를 테스트에서 고정할 수 있도록 시스템 시계를 빈으로 둔다.
 */
@Configuration
public class ClockConfig {

  @Bean
  public Clock clock() {
    return Clock.systemDefaultZone();
  }
}
