package me.ngyu.loanmaru.application.screening.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import me.ngyu.loanmaru.application.product.domain.ProductCode;
import me.ngyu.loanmaru.application.product.domain.ScreeningThresholds;
import me.ngyu.loanmaru.application.screening.domain.DsrRule.Decision;
import me.ngyu.loanmaru.application.screening.domain.DsrRule.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DsrRuleTest {

  // 기준값 버전 2026-11-01.v3: DSR 40%, 감액 단위 10만 원, 대출 기간 5년
  private static final ScreeningThresholds THRESHOLDS =
          new ScreeningThresholds(1, 6, 30, new BigDecimal("40.00"), 100_000L, 5);
  private static final BigDecimal RATE = new BigDecimal("6.00");

  // 연소득 1,300만 원이면 기준 원리금은 520만 원이고, 기존 대출이 없을 때 최대 금액은 520만 ÷ 0.26 = 2,000만 원이다.
  private static final long INCOME = 13_000_000L;

  @Test
  @DisplayName("신청 건을 더한 DSR이 기준보다 낮으면 신청 금액으로 통과한다.")
  void withinLimit() {
    Result result = DsrRule.judge(10_000_000L, INCOME, 0, RATE, THRESHOLDS);

    assertThat(result).isEqualTo(new Result(Decision.PASS, 10_000_000L));
  }

  @Test
  @DisplayName("신청 건을 더한 DSR이 기준과 정확히 같으면 신청 금액으로 통과한다.")
  void exactlyAtLimit() {
    Result result = DsrRule.judge(20_000_000L, INCOME, 0, RATE, THRESHOLDS);

    assertThat(result).isEqualTo(new Result(Decision.PASS, 20_000_000L));
    assertThat(dsr(20_000_000L, INCOME, 0)).isEqualByComparingTo("40");
  }

  @Test
  @DisplayName("기준을 1원이라도 넘으면 DSR이 기준과 같아지는 최대 가능 금액으로 감액한다.")
  void overLimitByOneWon() {
    Result result = DsrRule.judge(20_000_001L, INCOME, 0, RATE, THRESHOLDS);

    assertThat(result).isEqualTo(new Result(Decision.REDUCE, 20_000_000L));
  }

  @ParameterizedTest(name = "연소득 {0}, 기존 원리금 {1}, 신청 {2}")
  @CsvSource({
          "50000000, 11688000, 100000000",
          "37000000, 3000000, 80000000",
          "24000000, 0, 50000000",
          "123456789, 7654321, 300000000"
  })
  @DisplayName("감액한 금액은 DSR이 기준 이하이고, 감액 단위를 하나 더하면 기준을 넘는 최대 금액이다.")
  void reducedAmountKeepsLimit(long income, long existing, long requested) {
    Result result = DsrRule.judge(requested, income, existing, RATE, THRESHOLDS);

    assertThat(result.decision()).isEqualTo(Decision.REDUCE);
    assertThat(result.approvedAmount() % THRESHOLDS.reductionUnitAmount()).isZero();
    assertThat(dsr(result.approvedAmount(), income, existing)).isLessThanOrEqualTo(new BigDecimal("40"));
    assertThat(dsr(result.approvedAmount() + THRESHOLDS.reductionUnitAmount(), income, existing))
            .isGreaterThan(new BigDecimal("40"));
  }

  @Test
  @DisplayName("기존 대출만으로 기준을 넘으면 거절한다.")
  void existingDebtOverLimit() {
    Result result = DsrRule.judge(10_000_000L, 20_000_000L, 9_000_000L, RATE, THRESHOLDS);

    assertThat(result).isEqualTo(new Result(Decision.REJECT, 0));
  }

  @Test
  @DisplayName("최대 가능 금액이 감액 단위보다 작아 절사하면 0이 되는 경우 거절한다.")
  void maxAmountBelowUnit() {
    // 남은 원리금 여력 2만 원 ÷ 0.26 = 76,923원이라 10만 원 단위로 절사하면 0이다.
    Result result = DsrRule.judge(10_000_000L, INCOME, 5_180_000L, RATE, THRESHOLDS);

    assertThat(result).isEqualTo(new Result(Decision.REJECT, 0));
  }

  @Test
  @DisplayName("명세 예시 고객은 자사 748만 8천 원과 타 기관 420만 원을 더해 3,190만 원으로 감액된다.")
  void specSample() {
    // CI-8f3a2b1c9d4e: 계정계 정상 계좌 연간 원리금 7,488,000원, 대외계 4,200,000원. 연소득 5,000만 원 가정.
    long existing = DsrRule.sumActiveAnnualRepayment(
            List.of(new LoanAccount("110000000001", ProductCode.L01, "01", 7_488_000L))) + 4_200_000L;

    Result requestedTooMuch = DsrRule.judge(50_000_000L, 50_000_000L, existing, RATE, THRESHOLDS);
    Result requestedWithin = DsrRule.judge(30_000_000L, 50_000_000L, existing, RATE, THRESHOLDS);

    assertThat(requestedTooMuch).isEqualTo(new Result(Decision.REDUCE, 31_900_000L));
    assertThat(requestedWithin).isEqualTo(new Result(Decision.PASS, 30_000_000L));
  }

  @Test
  @DisplayName("자사 연간 원리금은 정상 계좌만 더하고 완제·해지 계좌는 제외한다.")
  void sumActiveAnnualRepayment() {
    List<LoanAccount> accounts = List.of(
            new LoanAccount("110000000001", ProductCode.L01, "01", 7_488_000L),
            new LoanAccount("110000000001", ProductCode.L03, "01", 1_000_000L),
            new LoanAccount("110000000001", ProductCode.L01, "02", 2_496_000L),
            new LoanAccount("110000000001", ProductCode.L01, "09", 2_496_000L));

    assertThat(DsrRule.sumActiveAnnualRepayment(accounts)).isEqualTo(8_488_000L);
  }

  // 명세 공식 그대로 DSR(%)을 계산한다. 규칙 구현과 독립적으로 결과를 검증하려고 둔다.
  private static BigDecimal dsr(long amount, long income, long existing) {
    BigDecimal principal = BigDecimal.valueOf(amount)
            .divide(BigDecimal.valueOf(THRESHOLDS.loanTermYears()), 10, RoundingMode.HALF_UP);
    BigDecimal interest = BigDecimal.valueOf(amount).multiply(RATE).movePointLeft(2);
    return BigDecimal.valueOf(existing).add(principal).add(interest)
            .multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(income), 10, RoundingMode.HALF_UP);
  }
}
