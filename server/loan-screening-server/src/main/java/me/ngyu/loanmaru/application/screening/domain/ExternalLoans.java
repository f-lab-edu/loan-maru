package me.ngyu.loanmaru.application.screening.domain;

/**
 * 대외계에서 고객의 타 금융기관 대출을 조회한다.
 */
public interface ExternalLoans {

  /**
   * 타 금융기관 대출의 연간 원리금 상환액 합계를 돌려준다. 대출이 없으면 0이다.
   */
  long sumAnnualRepaymentAmount(String custCi);
}
