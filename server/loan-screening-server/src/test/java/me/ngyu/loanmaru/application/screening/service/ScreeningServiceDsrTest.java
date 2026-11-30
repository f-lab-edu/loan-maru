package me.ngyu.loanmaru.application.screening.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import me.ngyu.loanmaru.application.product.domain.ProductCode;
import me.ngyu.loanmaru.application.screening.domain.DsrRule.Decision;
import me.ngyu.loanmaru.application.screening.domain.DsrRule.Result;
import me.ngyu.loanmaru.application.screening.domain.ExternalLoans;
import me.ngyu.loanmaru.application.screening.domain.LoanAccount;
import me.ngyu.loanmaru.application.screening.domain.LoanAccounts;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * data.sql의 현재 기준값 버전(L01 DSR 적용, 금리 6%, L03 미적용)으로 판정한다. 외부 조회만 대역으로 바꾼다.
 */
@SpringBootTest
class ScreeningServiceDsrTest {

  private static final String CUST_CI = "CI-8f3a2b1c9d4e";

  @Autowired
  private ScreeningService screeningService;

  @MockitoBean
  private LoanAccounts loanAccounts;

  @MockitoBean
  private ExternalLoans externalLoans;

  @Test
  @DisplayName("DSR 적용 상품은 자사 정상 계좌와 타 기관 연간 원리금을 더해 기준을 넘는 금액을 감액한다.")
  void reducesDsrAppliedProduct() {
    given(loanAccounts.findByCustCi(CUST_CI)).willReturn(List.of(
            new LoanAccount("110000000001", ProductCode.L01, "01", 7_488_000L),
            new LoanAccount("110000000001", ProductCode.L01, "02", 2_496_000L)));
    given(externalLoans.sumAnnualRepaymentAmount(CUST_CI)).willReturn(4_200_000L);

    Result result = screeningService.checkDsr(CUST_CI, ProductCode.L01, 50_000_000L, 50_000_000L);

    assertThat(result).isEqualTo(new Result(Decision.REDUCE, 31_900_000L));
  }

  @Test
  @DisplayName("DSR 미적용 상품은 외부 조회 없이 신청 금액으로 통과한다.")
  void passesProductWithoutDsr() {
    Result result = screeningService.checkDsr(CUST_CI, ProductCode.L03, 3_000_000L, 0L);

    assertThat(result).isEqualTo(new Result(Decision.PASS, 3_000_000L));
    verifyNoInteractions(loanAccounts, externalLoans);
  }
}
