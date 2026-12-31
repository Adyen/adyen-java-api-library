package com.adyen.service.balanceplatform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.adyen.BaseTest;
import com.adyen.Client;
import com.adyen.constants.ApiConstants.HttpMethod;
import com.adyen.model.RequestOptions;
import com.adyen.model.balanceplatform.ExecutionResult;
import com.adyen.model.balanceplatform.PayoutScheduleExecutions;
import com.adyen.model.balanceplatform.PayoutSweepExecution;
import com.adyen.model.balanceplatform.PayoutSweepExecutions;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

public class PayoutExecutionsApiTest extends BaseTest {

  private static final String BASE_URL = "https://balanceplatform-api-test.adyen.com/bcl/v2";
  private static final String SWEEP_URL =
      BASE_URL + "/balanceAccounts/BA123/sweeps/SWPC123/executions";
  private static final String MANAGED_URL =
      BASE_URL + "/balanceAccounts/BA123/payoutSchedules/PS123/executions";

  @Test
  public void testReadsSweepExecutionResultsDetailsDatesAndPagination() throws Exception {
    Client client = createMockClientFromFile("mocks/balancePlatform/PayoutSweepExecutions.json");

    PayoutSweepExecutions response =
        new CustomPayoutSchedulesSweepsApi(client).getSweepExecutions("BA123", "SWPC123");

    assertGetRequest(client, SWEEP_URL, null, Map.of());
    assertEquals(2, response.getSweepExecutions().size());
    PayoutSweepExecution succeeded = response.getSweepExecutions().get(0);
    assertEquals("SWPE12345678901234567890123456", succeeded.getId());
    assertEquals(ExecutionResult.SUCCEEDED, succeeded.getResult());
    assertEquals(OffsetDateTime.parse("2026-02-16T08:00:00+02:00"), succeeded.getTriggeredAt());
    assertEquals("4VXLNP68FCFE5FQ1", succeeded.getResultDetails().getTransferId());
    assertFalse(succeeded.getResultDetails().getSweepConfigurationDisabled());
    assertNull(succeeded.getResultDetails().getReason());
    PayoutSweepExecution failed = response.getSweepExecutions().get(1);
    assertEquals(ExecutionResult.FAILED, failed.getResult());
    assertEquals("Counterparty account blocked", failed.getResultDetails().getReason());
    assertEquals("counterpartyAccountBlocked", failed.getResultDetails().getReasonCode());
    assertTrue(failed.getResultDetails().getSweepConfigurationDisabled());
    assertNull(failed.getResultDetails().getTransferId());
    assertEquals(SWEEP_URL + "?cursor=next", response.getLink().getNext().getHref());
    assertEquals(SWEEP_URL + "?cursor=previous", response.getLink().getPrevious().getHref());
  }

  @ParameterizedTest
  @MethodSource("sweepQueryParameters")
  public void testSendsOnlyTheSuppliedSweepFilters(
      String results, Integer limit, String cursor, Map<String, String> query) throws Exception {
    Client client = createMockClientFromResponse("{\"sweepExecutions\":[],\"link\":{}}");
    RequestOptions options = new RequestOptions().idempotencyKey("sweep-executions");

    PayoutSweepExecutions response =
        new CustomPayoutSchedulesSweepsApi(client)
            .getSweepExecutions("BA123", "SWPC123", results, limit, cursor, options);

    assertGetRequest(client, SWEEP_URL, options, query);
    assertTrue(response.getSweepExecutions().isEmpty());
  }

  static Stream<Arguments> sweepQueryParameters() {
    return Stream.of(
        Arguments.of("failed", null, null, Map.of("results", "failed")),
        Arguments.of(null, 10, null, Map.of("limit", "10")),
        Arguments.of(null, null, "next+/=", Map.of("cursor", "next+/=")),
        Arguments.of(
            "succeeded,failed",
            20,
            "next",
            Map.of("results", "succeeded,failed", "limit", "20", "cursor", "next")));
  }

  @Test
  public void testRejectsMissingSweepPathParametersBeforeMakingAnyRequest() {
    Client client = createMockClientFromResponse("{}");
    CustomPayoutSchedulesSweepsApi service = new CustomPayoutSchedulesSweepsApi(client);

    assertThrows(IllegalArgumentException.class, () -> service.getSweepExecutions(null, "SWPC123"));
    assertThrows(IllegalArgumentException.class, () -> service.getSweepExecutions("BA123", null));
    verifyNoInteractions(client.getHttpClient());
  }

  @ParameterizedTest
  @ValueSource(strings = {"succeeded", "failed", "succeeded,failed"})
  public void testSendsManagedPayoutResultsAsACommaSeparatedString(String results)
      throws Exception {
    Client client =
        createMockClientFromResponse(
            "{\"payoutScheduleExecutions\":[{\"id\":\"PS1\",\"result\":\"failed\"}],\"link\":{}}");
    RequestOptions options = new RequestOptions().idempotencyKey("managed-executions");

    PayoutScheduleExecutions response =
        new ManagedPayoutSchedulesApi(client)
            .getPayoutScheduleExecutions("BA123", "PS123", results, 10, 1, options);

    assertGetRequest(
        client, MANAGED_URL, options, Map.of("results", results, "limit", "10", "offset", "1"));
    assertEquals(ExecutionResult.FAILED, response.getPayoutScheduleExecutions().get(0).getResult());
  }

  @Test
  public void testRetainsTheManagedPayoutConvenienceOverloadWithoutAResultsFilter()
      throws Exception {
    Client client = createMockClientFromResponse("{\"payoutScheduleExecutions\":[],\"link\":{}}");

    PayoutScheduleExecutions response =
        new ManagedPayoutSchedulesApi(client).getPayoutScheduleExecutions("BA123", "PS123", 1);

    assertGetRequest(client, MANAGED_URL, null, Map.of("offset", "1"));
    assertTrue(response.getPayoutScheduleExecutions().isEmpty());
  }

  private void assertGetRequest(
      Client client, String url, RequestOptions options, Map<String, String> query)
      throws Exception {
    verify(client.getHttpClient())
        .request(url, null, client.getConfig(), false, options, HttpMethod.GET, query);
  }
}
