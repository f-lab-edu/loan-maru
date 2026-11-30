package me.ngyu.loanmaru.application.screening.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import me.ngyu.loanmaru.application.product.domain.ProductCode;
import me.ngyu.loanmaru.application.screening.domain.DsrRule.Decision;
import me.ngyu.loanmaru.application.screening.domain.DsrRule.Result;
import me.ngyu.loanmaru.common.exception.ApplicationException;
import me.ngyu.loanmaru.common.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 실행 중인 account-server와 credit-info-server를 실제로 호출한다. 두 서버 URL이 모두 있을 때만 돈다.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "ACCOUNT_SERVER_URL", matches = ".+")
@EnabledIfEnvironmentVariable(named = "CREDIT_INFO_SERVER_URL", matches = ".+")
class ScreeningServiceCreditInfoServerTest {

  @Autowired
  private ScreeningService screeningService;

  @Test
  @DisplayName("자사·타 기관 대출이 있는 고객이 기준을 넘게 신청하면 감액한다.")
  void reducesWithRealServers() {
    Result result =
            screeningService.checkDsr("CI-8f3a2b1c9d4e", ProductCode.L01, 50_000_000L, 50_000_000L);

    assertThat(result).isEqualTo(new Result(Decision.REDUCE, 31_900_000L));
  }

  @Test
  @DisplayName("대외계가 조회 실패로 응답하면 외부 시스템 장애 예외를 던진다.")
  void creditInfoFailure() {
    assertThatThrownBy(() ->
            screeningService.checkDsr("CI-CREDIT-ERROR", ProductCode.L01, 10_000_000L, 50_000_000L))
            .isInstanceOf(ApplicationException.class)
            .extracting("errorCode")
            .isEqualTo(ErrorCode.EXTERNAL_SYSTEM_UNAVAILABLE);
  }
}
