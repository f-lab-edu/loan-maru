package me.ngyu.loanmaru.application.screening.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import me.ngyu.loanmaru.application.product.domain.Eligibility;
import me.ngyu.loanmaru.application.screening.domain.ProductLimitResult.Outcome;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ProductLimitRuleTest {

  private static final Eligibility L01 = new Eligibility(null, 24_000_000L, true);
  private static final long L01_MAX = 100_000_000L;
  private static final Eligibility L03 = new Eligibility(19, null, false);
  private static final long L03_MAX = 3_000_000L;

  @ParameterizedTest(name = "{0}")
  @MethodSource("cases")
  @DisplayName("자격을 충족하지 못하면 거절하고, 최대 한도를 넘는 신청 금액은 최대 한도로 감액한다.")
  void judge(String description, Eligibility eligibility, long maxLimitAmount,
          ScreeningApplicant applicant, Outcome outcome, Long approvedAmount) {
    assertThat(ProductLimitRule.judge(eligibility, maxLimitAmount, applicant))
            .isEqualTo(new ProductLimitResult(outcome, approvedAmount));
  }

  static Stream<Arguments> cases() {
    return Stream.of(
            Arguments.of("L01 연소득이 기준과 같고 재직 중이면 신청 금액대로 승인한다", L01, L01_MAX,
                    new ScreeningApplicant(30, 24_000_000L, true, 50_000_000L),
                    Outcome.APPROVED, 50_000_000L),
            Arguments.of("L01 연소득이 기준보다 1원 적으면 거절한다", L01, L01_MAX,
                    new ScreeningApplicant(30, 23_999_999L, true, 50_000_000L),
                    Outcome.REJECTED, null),
            Arguments.of("L01 재직 중이 아니면 거절한다", L01, L01_MAX,
                    new ScreeningApplicant(30, 50_000_000L, false, 50_000_000L),
                    Outcome.REJECTED, null),
            Arguments.of("L01은 나이 기준이 없어 18세도 승인한다", L01, L01_MAX,
                    new ScreeningApplicant(18, 30_000_000L, true, 10_000_000L),
                    Outcome.APPROVED, 10_000_000L),
            Arguments.of("L01 신청 금액이 최대 한도와 같으면 그대로 승인한다", L01, L01_MAX,
                    new ScreeningApplicant(30, 30_000_000L, true, L01_MAX),
                    Outcome.APPROVED, L01_MAX),
            Arguments.of("L01 신청 금액이 최대 한도보다 1원 많으면 최대 한도로 감액한다", L01, L01_MAX,
                    new ScreeningApplicant(30, 30_000_000L, true, L01_MAX + 1),
                    Outcome.REDUCED, L01_MAX),
            Arguments.of("L03 정확히 19세면 소득·재직과 관계없이 승인한다", L03, L03_MAX,
                    new ScreeningApplicant(19, 0L, false, 1_000_000L),
                    Outcome.APPROVED, 1_000_000L),
            Arguments.of("L03 18세면 거절한다", L03, L03_MAX,
                    new ScreeningApplicant(18, 0L, false, 1_000_000L),
                    Outcome.REJECTED, null),
            Arguments.of("L03 신청 금액이 최대 한도와 같으면 그대로 승인한다", L03, L03_MAX,
                    new ScreeningApplicant(40, 0L, false, L03_MAX),
                    Outcome.APPROVED, L03_MAX),
            Arguments.of("L03 신청 금액이 최대 한도보다 1원 많으면 최대 한도로 감액한다", L03, L03_MAX,
                    new ScreeningApplicant(40, 0L, false, L03_MAX + 1),
                    Outcome.REDUCED, L03_MAX),
            Arguments.of("자격 미충족이면 한도를 넘어도 감액하지 않고 거절한다", L03, L03_MAX,
                    new ScreeningApplicant(18, 0L, false, L03_MAX + 1),
                    Outcome.REJECTED, null)
    );
  }
}
