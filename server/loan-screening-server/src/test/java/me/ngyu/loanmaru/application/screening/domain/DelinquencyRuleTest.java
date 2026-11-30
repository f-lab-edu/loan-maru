package me.ngyu.loanmaru.application.screening.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class DelinquencyRuleTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);
  private static final LocalDate WINDOW_START = LocalDate.of(2026, 5, 30);
  private static final int LOOKBACK_MONTHS = 6;
  private static final int MIN_OVERDUE_DAYS = 30;

  @ParameterizedTest(name = "{0}")
  @MethodSource("cases")
  @DisplayName("기준 기간과 겹치는 연체 중 기준 일수 이상인 연체가 없을 때만 통과한다.")
  void passes(String description, List<Delinquency> delinquencies, boolean expected) {
    assertThat(DelinquencyRule.passes(delinquencies, TODAY, LOOKBACK_MONTHS, MIN_OVERDUE_DAYS))
            .isEqualTo(expected);
  }

  static Stream<Arguments> cases() {
    return Stream.of(
            Arguments.of("연체가 없으면 통과한다", List.of(), true),
            Arguments.of("기준 기간 안에 끝난 30일 연체는 거절한다",
                    List.of(new Delinquency(TODAY.minusDays(10), 30)), false),
            Arguments.of("기준 기간 안에 끝났어도 29일 연체는 통과한다",
                    List.of(new Delinquency(TODAY.minusDays(10), 29)), true),
            Arguments.of("진행 중인 30일 이상 연체는 거절한다",
                    List.of(new Delinquency(null, 45)), false),
            Arguments.of("진행 중이어도 29일 연체는 통과한다",
                    List.of(new Delinquency(null, 29)), true),
            Arguments.of("정확히 6개월 전에 끝난 연체는 기준 기간에 걸쳐 거절한다",
                    List.of(new Delinquency(WINDOW_START, 30)), false),
            Arguments.of("6개월보다 하루 전에 끝난 연체는 기준 기간 밖이라 통과한다",
                    List.of(new Delinquency(WINDOW_START.minusDays(1), 90)), true),
            Arguments.of("여러 건 중 한 건이라도 기준을 넘으면 거절한다",
                    List.of(new Delinquency(WINDOW_START.minusDays(1), 90),
                            new Delinquency(TODAY.minusDays(1), 5),
                            new Delinquency(TODAY.minusDays(30), 31)), false)
    );
  }
}
