package me.ngyu.loanmaru.application.screening.domain;

import java.time.LocalDate;

/**
 * 자사 여신 계좌의 연체 한 건. 판정에 필요한 값만 둔다.
 *
 * @param endDate 연체가 끝난 날. 진행 중인 연체는 {@code null}이다.
 * @param overdueDays 연체 일수
 */
public record Delinquency(LocalDate endDate, int overdueDays) {
}
