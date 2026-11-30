package me.ngyu.loanmaru.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import me.ngyu.loanmaru.common.exception.ApplicationException;
import me.ngyu.loanmaru.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class CreditInfoClientTest {

  private static final String BASE_URL = "http://credit-info-server";
  private static final String CUST_CI = "CI-8f3a2b1c9d4e";

  private MockRestServiceServer server;
  private CreditInfoClient creditInfoClient;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    creditInfoClient = new CreditInfoClient(builder, BASE_URL);
  }

  @Test
  @DisplayName("대외계에서 타 기관 대출을 조회해 연간 원리금을 합산한다.")
  void sumAnnualRepaymentAmount() {
    server.expect(requestTo(BASE_URL + "/credit/loan/inquiry"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().json("{\"custCi\":\"" + CUST_CI + "\"}", JsonCompareMode.STRICT))
            .andRespond(withSuccess("""
                    {
                      "status": "SUCCESS",
                      "baseDateTime": "2026-11-30T10:00:00",
                      "loanList": [
                        {"institutionCd": "B004", "loanTpCd": "CREDIT", "balance": 15000000, "annualRepaymentAmount": 4200000},
                        {"institutionCd": "B007", "loanTpCd": "CARD", "balance": 2000000, "annualRepaymentAmount": 800000}
                      ]
                    }
                    """, MediaType.APPLICATION_JSON));

    assertThat(creditInfoClient.sumAnnualRepaymentAmount(CUST_CI)).isEqualTo(5_000_000L);
    server.verify();
  }

  @Test
  @DisplayName("타 기관 대출이 없으면 연간 원리금 합계는 0이다.")
  void noLoans() {
    server.expect(requestTo(BASE_URL + "/credit/loan/inquiry"))
            .andRespond(withSuccess("""
                    {"status": "SUCCESS", "baseDateTime": "2026-11-30T10:00:00", "loanList": []}
                    """, MediaType.APPLICATION_JSON));

    assertThat(creditInfoClient.sumAnnualRepaymentAmount(CUST_CI)).isZero();
  }

  @Test
  @DisplayName("대외계가 status FAIL을 주면 외부 시스템 장애 예외를 던진다.")
  void failStatus() {
    server.expect(requestTo(BASE_URL + "/credit/loan/inquiry"))
            .andRespond(withSuccess("""
                    {"status": "FAIL", "baseDateTime": null, "loanList": null}
                    """, MediaType.APPLICATION_JSON));

    assertThatThrownBy(() -> creditInfoClient.sumAnnualRepaymentAmount(CUST_CI))
            .isInstanceOf(ApplicationException.class)
            .extracting("errorCode")
            .isEqualTo(ErrorCode.EXTERNAL_SYSTEM_UNAVAILABLE);
  }

  @Test
  @DisplayName("대외계 통신이 실패하면 외부 시스템 장애 예외를 던진다.")
  void communicationFailure() {
    server.expect(requestTo(BASE_URL + "/credit/loan/inquiry"))
            .andRespond(withServerError());

    assertThatThrownBy(() -> creditInfoClient.sumAnnualRepaymentAmount(CUST_CI))
            .isInstanceOf(ApplicationException.class)
            .extracting("errorCode")
            .isEqualTo(ErrorCode.EXTERNAL_SYSTEM_UNAVAILABLE);
  }
}
