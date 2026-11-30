package me.ngyu.loanmaru.infrastructure.client;

import java.util.List;
import me.ngyu.loanmaru.application.screening.domain.ExternalLoans;
import me.ngyu.loanmaru.common.exception.ApplicationException;
import me.ngyu.loanmaru.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 대외계의 타 금융기관 대출 조회를 호출한다.
 */
@Component
public class CreditInfoClient implements ExternalLoans {

  private static final String LOAN_INQUIRY_PATH = "/credit/loan/inquiry";
  private static final String SUCCESS_STATUS = "SUCCESS";

  private final RestClient restClient;

  @Autowired
  public CreditInfoClient(@Value("${client.credit-info.url}") String baseUrl) {
    this(RestClient.builder(), baseUrl);
  }

  CreditInfoClient(RestClient.Builder builder, String baseUrl) {
    this.restClient = builder.baseUrl(baseUrl).build();
  }

  @Override
  public long sumAnnualRepaymentAmount(String custCi) {
    LoanInquiryResponse response = requestLoans(custCi);
    // 대외계는 HTTP 200에 status FAIL로 조회 실패를 알린다. DSR을 판정할 수 없으므로 장애로 처리한다.
    if (response == null
            || !SUCCESS_STATUS.equals(response.status())
            || response.loanList() == null) {
      throw new ApplicationException(ErrorCode.EXTERNAL_SYSTEM_UNAVAILABLE);
    }
    return response.loanList().stream()
            .mapToLong(Loan::annualRepaymentAmount)
            .sum();
  }

  private LoanInquiryResponse requestLoans(String custCi) {
    try {
      return restClient.post()
              .uri(LOAN_INQUIRY_PATH)
              .body(new LoanInquiryRequest(custCi))
              .retrieve()
              .body(LoanInquiryResponse.class);
    } catch (RestClientException exception) {
      throw new ApplicationException(ErrorCode.EXTERNAL_SYSTEM_UNAVAILABLE, exception);
    }
  }

  private record LoanInquiryRequest(String custCi) {
  }

  private record LoanInquiryResponse(String status, String baseDateTime, List<Loan> loanList) {
  }

  private record Loan(String institutionCd, long annualRepaymentAmount) {
  }
}
