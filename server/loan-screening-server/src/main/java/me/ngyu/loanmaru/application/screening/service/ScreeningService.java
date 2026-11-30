package me.ngyu.loanmaru.application.screening.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import me.ngyu.loanmaru.application.product.domain.LoanProductCatalogRepository;
import me.ngyu.loanmaru.application.product.domain.ProductCode;
import me.ngyu.loanmaru.application.product.domain.ScreeningThresholds;
import me.ngyu.loanmaru.application.screening.domain.Delinquencies;
import me.ngyu.loanmaru.application.screening.domain.Delinquency;
import me.ngyu.loanmaru.application.screening.domain.DelinquencyRule;
import me.ngyu.loanmaru.application.screening.domain.DuplicateLoanRule;
import me.ngyu.loanmaru.application.screening.domain.LoanAccount;
import me.ngyu.loanmaru.application.screening.domain.LoanAccounts;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ScreeningService {

  private final LoanAccounts loanAccounts;
  private final Delinquencies delinquencies;
  private final LoanProductCatalogRepository loanProductCatalogRepository;
  private final Clock clock;

  public boolean checkDuplicateLoan(String custCi, ProductCode product) {
    int maxCount = loanProductCatalogRepository.findCurrent().thresholds().duplicateLoanMaxCount();
    List<LoanAccount> accounts = loanAccounts.findByCustCi(custCi);
    return DuplicateLoanRule.passes(accounts, product, maxCount);
  }

  public boolean checkDelinquency(String custCi) {
    List<String> accountNos = loanAccounts.findByCustCi(custCi).stream()
            .map(LoanAccount::accountNo)
            .toList();
    if (accountNos.isEmpty()) {
      return true;
    }
    ScreeningThresholds thresholds = loanProductCatalogRepository.findCurrent().thresholds();
    List<Delinquency> found = delinquencies.findByAccountNos(accountNos);
    return DelinquencyRule.passes(
            found,
            LocalDate.now(clock),
            thresholds.delinquencyLookbackMonths(),
            thresholds.delinquencyMinOverdueDays());
  }
}
