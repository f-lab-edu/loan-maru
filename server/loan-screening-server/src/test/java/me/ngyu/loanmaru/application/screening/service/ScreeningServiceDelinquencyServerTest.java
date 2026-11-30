package me.ngyu.loanmaru.application.screening.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 실행 중인 account-server와 delinquency-server를 실제로 호출한다.
 * ACCOUNT_SERVER_URL과 DELINQUENCY_SERVER_URL이 모두 있을 때만 돈다.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "ACCOUNT_SERVER_URL", matches = ".+")
@EnabledIfEnvironmentVariable(named = "DELINQUENCY_SERVER_URL", matches = ".+")
class ScreeningServiceDelinquencyServerTest {

  @Autowired
  private ScreeningService screeningService;

  @Test
  @DisplayName("자사 계좌에 기준 기간 안의 기준 일수 이상 연체가 있으면 거절한다.")
  void rejectsDelinquentCustomer() {
    assertThat(screeningService.checkDelinquency("CI-DELINQUENT")).isFalse();
  }

  @Test
  @DisplayName("자사 계좌에 연체 이력이 없으면 통과한다.")
  void passesCustomerWithoutDelinquency() {
    assertThat(screeningService.checkDelinquency("CI-DUPLICATE")).isTrue();
  }
}
