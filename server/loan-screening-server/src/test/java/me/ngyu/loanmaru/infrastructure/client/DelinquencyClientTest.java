package me.ngyu.loanmaru.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.LocalDate;
import java.util.List;
import me.ngyu.loanmaru.application.screening.domain.Delinquency;
import me.ngyu.loanmaru.common.exception.ApplicationException;
import me.ngyu.loanmaru.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class DelinquencyClientTest {

  private static final String BASE_URL = "http://delinquency-server";
  private static final List<String> ACCOUNT_NOS = List.of("110012345678", "110000000004");
  private static final String REQUEST_URL =
          BASE_URL + "/delinquencies?acctNo=110012345678&acctNo=110000000004";

  private MockRestServiceServer server;
  private DelinquencyClient delinquencyClient;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    delinquencyClient = new DelinquencyClient(builder, BASE_URL);
  }

  @Test
  @DisplayName("여러 계좌번호로 한 번에 조회하고 모든 계좌의 연체를 하나의 목록으로 돌려준다.")
  void findByAccountNos() {
    server.expect(requestTo(REQUEST_URL))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("""
                    {
                      "results": [
                        {
                          "acctNo": "110012345678",
                          "delinquencies": [
                            {"delinquencyId": "D202606001", "startDate": "2026-06-10",
                             "endDate": "2026-07-15", "overdueDays": 35}
                          ]
                        },
                        {
                          "acctNo": "110000000004",
                          "delinquencies": [
                            {"delinquencyId": "D000000004", "startDate": "2026-10-01",
                             "endDate": null, "overdueDays": 60}
                          ]
                        }
                      ]
                    }
                    """, MediaType.APPLICATION_JSON));

    List<Delinquency> delinquencies = delinquencyClient.findByAccountNos(ACCOUNT_NOS);

    assertThat(delinquencies).containsExactly(
            new Delinquency(LocalDate.of(2026, 7, 15), 35),
            new Delinquency(null, 60));
    server.verify();
  }

  @Test
  @DisplayName("여신사후관리가 503으로 응답하면 외부 시스템 장애 예외를 던진다.")
  void serviceUnavailable() {
    server.expect(requestTo(REQUEST_URL))
            .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

    assertThatThrownBy(() -> delinquencyClient.findByAccountNos(ACCOUNT_NOS))
            .isInstanceOf(ApplicationException.class)
            .extracting("errorCode")
            .isEqualTo(ErrorCode.EXTERNAL_SYSTEM_UNAVAILABLE);
  }

  @Test
  @DisplayName("여신사후관리가 500으로 응답하면 외부 시스템 장애 예외를 던진다.")
  void internalServerError() {
    server.expect(requestTo(REQUEST_URL))
            .andRespond(withServerError());

    assertThatThrownBy(() -> delinquencyClient.findByAccountNos(ACCOUNT_NOS))
            .isInstanceOf(ApplicationException.class)
            .extracting("errorCode")
            .isEqualTo(ErrorCode.EXTERNAL_SYSTEM_UNAVAILABLE);
  }
}
