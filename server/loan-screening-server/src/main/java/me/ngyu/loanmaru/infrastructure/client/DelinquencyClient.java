package me.ngyu.loanmaru.infrastructure.client;

import java.time.LocalDate;
import java.util.List;
import me.ngyu.loanmaru.application.screening.domain.Delinquencies;
import me.ngyu.loanmaru.application.screening.domain.Delinquency;
import me.ngyu.loanmaru.common.exception.ApplicationException;
import me.ngyu.loanmaru.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 여신사후관리의 연체 이력 조회 API를 계좌번호 여러 개로 한 번에 호출한다.
 */
@Component
public class DelinquencyClient implements Delinquencies {

  private static final String DELINQUENCY_LIST_PATH = "/delinquencies";

  private final RestClient restClient;

  @Autowired
  public DelinquencyClient(@Value("${client.delinquency.url}") String baseUrl) {
    this(RestClient.builder(), baseUrl);
  }

  DelinquencyClient(RestClient.Builder builder, String baseUrl) {
    this.restClient = builder.baseUrl(baseUrl).build();
  }

  @Override
  public List<Delinquency> findByAccountNos(List<String> accountNos) {
    DelinquencyListResponse response = requestDelinquencies(accountNos);
    if (response == null
            || response.results() == null
            || response.results().stream().anyMatch(result -> result.delinquencies() == null)) {
      throw new ApplicationException(ErrorCode.EXTERNAL_SYSTEM_UNAVAILABLE);
    }
    return response.results().stream()
            .flatMap(result -> result.delinquencies().stream())
            .map(item -> new Delinquency(item.endDate(), item.overdueDays()))
            .toList();
  }

  private DelinquencyListResponse requestDelinquencies(List<String> accountNos) {
    try {
      return restClient.get()
              .uri(uriBuilder -> uriBuilder.path(DELINQUENCY_LIST_PATH)
                      .queryParam("acctNo", accountNos.toArray())
                      .build())
              .retrieve()
              .body(DelinquencyListResponse.class);
    } catch (RestClientException exception) {
      throw new ApplicationException(ErrorCode.EXTERNAL_SYSTEM_UNAVAILABLE, exception);
    }
  }

  private record DelinquencyListResponse(List<Result> results) {
  }

  private record Result(String acctNo, List<Item> delinquencies) {
  }

  private record Item(
          String delinquencyId,
          LocalDate startDate,
          LocalDate endDate,
          int overdueDays
  ) {
  }
}
