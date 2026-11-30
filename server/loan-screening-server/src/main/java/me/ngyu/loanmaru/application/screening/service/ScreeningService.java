package me.ngyu.loanmaru.application.screening.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import me.ngyu.loanmaru.application.product.domain.LoanProduct;
import me.ngyu.loanmaru.application.product.domain.LoanProductCatalog;
import me.ngyu.loanmaru.application.product.domain.LoanProductCatalogRepository;
import me.ngyu.loanmaru.application.product.domain.ProductCode;
import me.ngyu.loanmaru.application.product.domain.ScreeningThresholds;
import me.ngyu.loanmaru.application.screening.domain.Delinquencies;
import me.ngyu.loanmaru.application.screening.domain.Delinquency;
import me.ngyu.loanmaru.application.screening.domain.DelinquencyRule;
import me.ngyu.loanmaru.application.screening.domain.DsrRule;
import me.ngyu.loanmaru.application.screening.domain.DuplicateLoanRule;
import me.ngyu.loanmaru.application.screening.domain.ExternalLoans;
import me.ngyu.loanmaru.application.screening.domain.LoanAccount;
import me.ngyu.loanmaru.application.screening.domain.LoanAccounts;
import me.ngyu.loanmaru.application.screening.domain.ProductLimitResult;
import me.ngyu.loanmaru.application.screening.domain.ProductLimitRule;
import me.ngyu.loanmaru.application.screening.domain.ScreeningApplicant;
import me.ngyu.loanmaru.common.exception.ApplicationException;
import me.ngyu.loanmaru.common.exception.ErrorCode;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ScreeningService {

  private final LoanAccounts loanAccounts;
  private final Delinquencies delinquencies;
  private final ExternalLoans externalLoans;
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

  public ProductLimitResult checkProductLimit(ProductCode product, ScreeningApplicant applicant) {
    LoanProduct loanProduct = findProduct(loanProductCatalogRepository.findCurrent(), product);
    return ProductLimitRule.judge(
            loanProduct.getEligibility(), loanProduct.getMaxLimitAmount(), applicant);
  }

  /**
   * DSR 적용 상품이면 자사·타 기관 연간 원리금을 조회해 판정하고, 아니면 외부 조회 없이 신청 금액으로 통과시킨다.
   */
  public DsrRule.Result checkDsr(
          String custCi, ProductCode productCode, long requestedAmount, long annualIncome) {
    LoanProductCatalog catalog = loanProductCatalogRepository.findCurrent();
    LoanProduct product = findProduct(catalog, productCode);
    if (!product.isDsrApplied()) {
      return DsrRule.Result.pass(requestedAmount);
    }
    long existingAnnualRepayment =
            DsrRule.sumActiveAnnualRepayment(loanAccounts.findByCustCi(custCi))
                    + externalLoans.sumAnnualRepaymentAmount(custCi);
    return DsrRule.judge(requestedAmount, annualIncome, existingAnnualRepayment,
            product.getInterestRate(), catalog.thresholds());
  }

  private static LoanProduct findProduct(LoanProductCatalog catalog, ProductCode productCode) {
    return catalog.products().stream()
            .filter(product -> product.getProductCode() == productCode)
            .findFirst()
            .orElseThrow(() -> new ApplicationException(ErrorCode.VALIDATION_ERROR));
  }
}
