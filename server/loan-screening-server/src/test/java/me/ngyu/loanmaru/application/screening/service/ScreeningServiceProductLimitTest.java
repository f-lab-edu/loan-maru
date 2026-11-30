package me.ngyu.loanmaru.application.screening.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import me.ngyu.loanmaru.application.product.domain.ProductCode;
import me.ngyu.loanmaru.application.screening.domain.ProductLimitResult;
import me.ngyu.loanmaru.application.screening.domain.ProductLimitResult.Outcome;
import me.ngyu.loanmaru.application.screening.domain.ScreeningApplicant;
import me.ngyu.loanmaru.common.exception.ApplicationException;
import me.ngyu.loanmaru.common.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ScreeningServiceProductLimitTest {

  @Autowired
  private ScreeningService screeningService;

  @Test
  @DisplayName("현재 기준값 버전의 상품 최대 한도를 넘는 신청 금액은 최대 한도로 감액한다.")
  void reducesToCurrentProductMaxLimit() {
    ScreeningApplicant applicant = new ScreeningApplicant(25, 0L, false, 5_000_000L);

    assertThat(screeningService.checkProductLimit(ProductCode.L03, applicant))
            .isEqualTo(new ProductLimitResult(Outcome.REDUCED, 3_000_000L));
  }

  @Test
  @DisplayName("현재 기준값 버전에 없는 상품이면 요청값 오류를 던진다.")
  void rejectsProductNotInCurrentCatalog() {
    ScreeningApplicant applicant = new ScreeningApplicant(25, 30_000_000L, true, 1_000_000L);

    assertThatThrownBy(() -> screeningService.checkProductLimit(ProductCode.L02, applicant))
            .isInstanceOf(ApplicationException.class)
            .extracting(e -> ((ApplicationException) e).getErrorCode())
            .isEqualTo(ErrorCode.VALIDATION_ERROR);
  }
}
