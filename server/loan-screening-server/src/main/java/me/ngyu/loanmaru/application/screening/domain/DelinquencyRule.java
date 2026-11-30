package me.ngyu.loanmaru.application.screening.domain;

import java.time.LocalDate;
import java.util.List;

/**
 * 기준 기간 안에 기준 일수 이상 연체한 이력이 없을 때만 통과시킨다.
 *
 * <p>기준 기간은 {@code today.minusMonths(lookbackMonths)}부터 오늘까지다. 연체 기간이 기준 기간과
 * 하루라도 겹치면, 즉 아직 끝나지 않았거나({@code endDate == null}) 기준 기간 시작일 이후(당일 포함)에
 * 끝났으면 기준 기간 안의 연체로 본다. 연체 일수는 기준 일수와 같으면 기준 이상으로 본다.
 */
public final class DelinquencyRule {

  private DelinquencyRule() {
  }

  public static boolean passes(
          List<Delinquency> delinquencies, LocalDate today, int lookbackMonths, int minOverdueDays) {
    LocalDate windowStart = today.minusMonths(lookbackMonths);
    return delinquencies.stream()
            .filter(delinquency -> overlapsWindow(delinquency, windowStart))
            .noneMatch(delinquency -> delinquency.overdueDays() >= minOverdueDays);
  }

  private static boolean overlapsWindow(Delinquency delinquency, LocalDate windowStart) {
    return delinquency.endDate() == null || !delinquency.endDate().isBefore(windowStart);
  }
}
