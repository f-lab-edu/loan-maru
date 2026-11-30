package me.ngyu.loanmaru.application.screening.domain;

/**
 * 상품 한도·자격 판정 결과. 거절이면 승인 금액은 null이다.
 */
public record ProductLimitResult(Outcome outcome, Long approvedAmount) {

  public enum Outcome {
    REJECTED,
    APPROVED,
    REDUCED
  }

  static ProductLimitResult rejected() {
    return new ProductLimitResult(Outcome.REJECTED, null);
  }

  static ProductLimitResult approved(long amount) {
    return new ProductLimitResult(Outcome.APPROVED, amount);
  }

  static ProductLimitResult reduced(long amount) {
    return new ProductLimitResult(Outcome.REDUCED, amount);
  }
}
