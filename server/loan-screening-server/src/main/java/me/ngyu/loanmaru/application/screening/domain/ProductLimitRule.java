package me.ngyu.loanmaru.application.screening.domain;

import me.ngyu.loanmaru.application.product.domain.Eligibility;

/**
 * 상품 신청 자격을 충족하지 못하면 거절하고, 신청 금액이 최대 한도를 넘으면 최대 한도로 감액한다.
 */
public final class ProductLimitRule {

  private ProductLimitRule() {
  }

  public static ProductLimitResult judge(
          Eligibility eligibility, long maxLimitAmount, ScreeningApplicant applicant) {
    if (!isEligible(eligibility, applicant)) {
      return ProductLimitResult.rejected();
    }
    if (applicant.requestedAmount() > maxLimitAmount) {
      return ProductLimitResult.reduced(maxLimitAmount);
    }
    return ProductLimitResult.approved(applicant.requestedAmount());
  }

  private static boolean isEligible(Eligibility eligibility, ScreeningApplicant applicant) {
    if (eligibility.minAge() != null && applicant.age() < eligibility.minAge()) {
      return false;
    }
    if (eligibility.minAnnualIncome() != null
            && applicant.annualIncome() < eligibility.minAnnualIncome()) {
      return false;
    }
    return !eligibility.employmentRequired() || applicant.employed();
  }
}
