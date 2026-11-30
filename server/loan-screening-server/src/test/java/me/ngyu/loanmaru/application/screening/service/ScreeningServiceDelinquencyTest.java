package me.ngyu.loanmaru.application.screening.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import me.ngyu.loanmaru.application.product.domain.LoanProductCatalog;
import me.ngyu.loanmaru.application.product.domain.LoanProductCatalogRepository;
import me.ngyu.loanmaru.application.product.domain.ProductCode;
import me.ngyu.loanmaru.application.product.domain.ScreeningThresholds;
import me.ngyu.loanmaru.application.screening.domain.Delinquencies;
import me.ngyu.loanmaru.application.screening.domain.Delinquency;
import me.ngyu.loanmaru.application.screening.domain.LoanAccount;
import me.ngyu.loanmaru.application.screening.domain.LoanAccounts;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreeningServiceDelinquencyTest {

  private static final String CUST_CI = "CI-DELINQUENT";
  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
  private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);
  private static final Clock CLOCK = Clock.fixed(TODAY.atStartOfDay(ZONE).toInstant(), ZONE);
  private static final LoanProductCatalogRepository CATALOG = () -> new LoanProductCatalog(
          "V1",
          List.of(),
          new ScreeningThresholds(1, 6, 30, new BigDecimal("40.00"), 1_000_000L, 5));

  private final List<List<String>> requestedAccountNos = new ArrayList<>();

  @Test
  @DisplayName("자사 계좌가 없으면 여신사후관리를 호출하지 않고 통과한다.")
  void passesWithoutAccounts() {
    ScreeningService service = service(List.of(), List.of());

    assertThat(service.checkDelinquency(CUST_CI)).isTrue();
    assertThat(requestedAccountNos).isEmpty();
  }

  @Test
  @DisplayName("모든 자사 계좌번호로 한 번에 조회해 기준 기간 안의 기준 일수 이상 연체가 있으면 거절한다.")
  void rejectsRecentDelinquency() {
    ScreeningService service = service(
            List.of(new LoanAccount("110000000004", ProductCode.L03, "01", 0L),
                    new LoanAccount("110000000006", ProductCode.L01, "02", 0L)),
            List.of(new Delinquency(TODAY.minusDays(30), 35)));

    assertThat(service.checkDelinquency(CUST_CI)).isFalse();
    assertThat(requestedAccountNos).containsExactly(List.of("110000000004", "110000000006"));
  }

  @Test
  @DisplayName("기준 기간보다 오래된 연체만 있으면 통과한다.")
  void passesOldDelinquency() {
    ScreeningService service = service(
            List.of(new LoanAccount("110000000004", ProductCode.L03, "01", 0L)),
            List.of(new Delinquency(TODAY.minusMonths(6).minusDays(1), 90)));

    assertThat(service.checkDelinquency(CUST_CI)).isTrue();
  }

  private ScreeningService service(List<LoanAccount> accounts, List<Delinquency> found) {
    LoanAccounts loanAccounts = custCi -> accounts;
    Delinquencies delinquencies = accountNos -> {
      requestedAccountNos.add(accountNos);
      return found;
    };
    return new ScreeningService(
            loanAccounts, delinquencies, custCi -> 0L, CATALOG, CLOCK);
  }
}
