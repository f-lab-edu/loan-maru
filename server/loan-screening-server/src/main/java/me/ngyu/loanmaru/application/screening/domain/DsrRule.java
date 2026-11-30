package me.ngyu.loanmaru.application.screening.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import me.ngyu.loanmaru.application.product.domain.ScreeningThresholds;

/**
 * 전 금융권 연간 원리금 합계가 연소득 대비 기준 비율(DSR)을 넘지 않는 금액만 승인한다.
 *
 * <p>DSR = (기존 연간 원리금 + 신청 건 연간 원리금) ÷ 연소득이고, 신청 건 연간 원리금 = 금액 ÷ 대출 기간(년) + 금액 ×
 * 금리다. 기준 비율과 금리는 퍼센트 값이다. 규제 사항이라 기준을 넘는 금액은 어떤 경우에도 승인하지 않는다.
 */
public final class DsrRule {

  private static final String ACTIVE_STATUS = "01";
  private static final BigDecimal PERCENT = BigDecimal.valueOf(100);

  private DsrRule() {
  }

  /**
   * 신청 금액이 기준 이내면 그대로, 넘으면 감액 단위로 절사한 최대 가능 금액으로 승인하고, 그 금액이 0 이하면 거절한다.
   */
  public static Result judge(
          long requestedAmount,
          long annualIncome,
          long existingAnnualRepayment,
          BigDecimal interestRate,
          ScreeningThresholds thresholds) {
    long maxAmount = maxAmount(annualIncome, existingAnnualRepayment, interestRate, thresholds);
    if (requestedAmount <= maxAmount) {
      return Result.pass(requestedAmount);
    }
    long unit = thresholds.reductionUnitAmount();
    long reducedAmount = Math.floorDiv(maxAmount, unit) * unit;
    if (reducedAmount <= 0) {
      return Result.reject();
    }
    return Result.reduce(reducedAmount);
  }

  /**
   * 자사 계좌 중 정상 계좌의 연간 원리금만 더한다. 완제·해지 계좌는 상환 의무가 없어 제외한다.
   */
  public static long sumActiveAnnualRepayment(List<LoanAccount> accounts) {
    return accounts.stream()
            .filter(account -> ACTIVE_STATUS.equals(account.statusCode()))
            .mapToLong(LoanAccount::annualRepaymentAmount)
            .sum();
  }

  /**
   * DSR이 기준 비율 이하가 되는 최대 신청 금액(원 단위 내림).
   *
   * <p>금액 × (1 ÷ 기간 + 금리 ÷ 100) ≤ 연소득 × 기준 ÷ 100 − 기존 원리금을 양변에 100 × 기간을 곱해 정리하면 금액 ≤
   * (연소득 × 기준 − 기존 원리금 × 100) × 기간 ÷ (100 + 금리 × 기간)이다. 나눗셈을 마지막 한 번만 하고 내림하므로 결과
   * 금액의 DSR은 기준을 넘지 않는다.
   */
  private static long maxAmount(
          long annualIncome,
          long existingAnnualRepayment,
          BigDecimal interestRate,
          ScreeningThresholds thresholds) {
    BigDecimal termYears = BigDecimal.valueOf(thresholds.loanTermYears());
    BigDecimal room = BigDecimal.valueOf(annualIncome)
            .multiply(thresholds.dsrLimitRate())
            .subtract(BigDecimal.valueOf(existingAnnualRepayment).multiply(PERCENT));
    BigDecimal factor = PERCENT.add(interestRate.multiply(termYears));
    return room.multiply(termYears)
            .divide(factor, 0, RoundingMode.FLOOR)
            .longValueExact();
  }

  public enum Decision {
    PASS,
    REDUCE,
    REJECT
  }

  /**
   * DSR 판정 결과. 승인 금액은 통과면 신청 금액, 감액이면 감액된 금액, 거절이면 0이다.
   */
  public record Result(Decision decision, long approvedAmount) {

    public static Result pass(long requestedAmount) {
      return new Result(Decision.PASS, requestedAmount);
    }

    static Result reduce(long reducedAmount) {
      return new Result(Decision.REDUCE, reducedAmount);
    }

    static Result reject() {
      return new Result(Decision.REJECT, 0);
    }
  }
}
