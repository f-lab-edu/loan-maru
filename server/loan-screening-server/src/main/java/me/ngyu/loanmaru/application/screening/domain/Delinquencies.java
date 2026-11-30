package me.ngyu.loanmaru.application.screening.domain;

import java.util.List;

/**
 * 여신사후관리에서 자사 여신 계좌의 연체 이력을 조회한다.
 */
public interface Delinquencies {

  List<Delinquency> findByAccountNos(List<String> accountNos);
}
