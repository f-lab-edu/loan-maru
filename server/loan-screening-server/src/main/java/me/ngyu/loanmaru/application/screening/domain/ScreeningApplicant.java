package me.ngyu.loanmaru.application.screening.domain;

/**
 * 심사에 쓰는 차주 정보와 신청 금액.
 */
public record ScreeningApplicant(
        int age,
        long annualIncome,
        boolean employed,
        long requestedAmount
) {
}
