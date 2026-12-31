package com.adyen.service.balanceplatform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.adyen.BaseTest;
import com.adyen.Client;
import com.adyen.constants.ApiConstants.HttpMethod;
import com.adyen.enums.Environment;
import com.adyen.model.RequestOptions;
import com.adyen.model.balanceplatform.AmountDTO;
import com.adyen.model.balanceplatform.AmountUpdate;
import com.adyen.model.balanceplatform.CreateRecurringTopUp;
import com.adyen.model.balanceplatform.RecurringTopUp;
import com.adyen.model.balanceplatform.RecurringTopUpUpdate;
import com.adyen.model.balanceplatform.RecurringTopUpsResult;
import com.adyen.model.balanceplatform.Schedule;
import com.adyen.model.balanceplatform.ScheduleType;
import com.adyen.model.balanceplatform.ScheduleUpdate;
import com.adyen.model.balanceplatform.TopUpAmount;
import com.adyen.model.balanceplatform.TopUpAmountUpdate;
import com.adyen.model.balanceplatform.TopUpCounterparty;
import com.adyen.model.balanceplatform.Trigger;
import com.adyen.model.balanceplatform.TriggerUpdate;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

public class RecurringTopUpsApiTest extends BaseTest {

  private static final String BALANCE_ACCOUNT_ID = "BA000000000000000000001";
  private static final String TOP_UP_ID = "TUPC0000000000000000000001";
  private static final String COLLECTION_URL =
      "https://balanceplatform-api-test.adyen.com/bcl/v2/balanceAccounts/"
          + BALANCE_ACCOUNT_ID
          + "/recurringTopUps";
  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test
  public void testCreatesFixedRecurringTopUpAndReadsTheWholeResource() throws Exception {
    Client client = createMockClientFromFile("mocks/balancePlatform/RecurringTopUp.json");
    CreateRecurringTopUp request =
        new CreateRecurringTopUp()
            .counterparty(
                new TopUpCounterparty().transferInstrumentId("SE000000000000000000000001"))
            .description("Daily account funding")
            .referenceForBeneficiary("FUNDING123")
            .status(CreateRecurringTopUp.StatusEnum.ACTIVE)
            .topUpAmount(new TopUpAmount().fixed(new AmountDTO().currency("EUR").value(1000L)))
            .trigger(
                new Trigger()
                    .schedule(new Schedule().type(ScheduleType.WEEKDAYS))
                    .threshold(new AmountDTO().currency("EUR").value(100L)));

    RecurringTopUp response =
        new RecurringTopUpsApi(client).createRecurringTopUp(BALANCE_ACCOUNT_ID, request);

    ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
    verify(client.getHttpClient())
        .request(
            eq(COLLECTION_URL),
            body.capture(),
            eq(client.getConfig()),
            eq(false),
            eq(null),
            eq(HttpMethod.POST),
            eq(null));
    assertEquals(
        MAPPER.readTree(getFileContents("mocks/balancePlatform/CreateRecurringTopUp.json")),
        MAPPER.readTree(body.getValue()));
    assertEquals(TOP_UP_ID, response.getId());
    assertEquals(
        "SE000000000000000000000001", response.getCounterparty().getTransferInstrumentId());
    assertEquals("Daily account funding", response.getDescription());
    assertEquals("FUNDING123", response.getReferenceForBeneficiary());
    assertEquals(RecurringTopUp.StatusEnum.ACTIVE, response.getStatus());
    assertEquals("EUR", response.getTopUpAmount().getFixed().getCurrency());
    assertEquals(1000L, response.getTopUpAmount().getFixed().getValue());
    assertEquals(ScheduleType.WEEKDAYS, response.getTrigger().getSchedule().getType());
    assertEquals(100L, response.getTrigger().getThreshold().getValue());
  }

  @ParameterizedTest
  @CsvSource({"weekdays,active", "weekly,inactive", "monthly,inactive"})
  public void testCreatesTargetTopUpsWithEveryScheduleAndRequestOptions(
      String schedule, String status) throws Exception {
    Client client = createMockClientFromFile("mocks/balancePlatform/RecurringTopUp.json");
    RequestOptions options = new RequestOptions().idempotencyKey("create-top-up");
    CreateRecurringTopUp request =
        new CreateRecurringTopUp()
            .counterparty(new TopUpCounterparty().transferInstrumentId("SE123"))
            .description("Target funding")
            .status(CreateRecurringTopUp.StatusEnum.fromValue(status))
            .topUpAmount(new TopUpAmount().target(new AmountDTO().currency("USD").value(5000L)))
            .trigger(new Trigger().schedule(new Schedule().type(ScheduleType.fromValue(schedule))));

    new RecurringTopUpsApi(client).createRecurringTopUp(BALANCE_ACCOUNT_ID, request, options);

    assertRequest(
        client,
        COLLECTION_URL,
        "{\"counterparty\":{\"transferInstrumentId\":\"SE123\"},"
            + "\"description\":\"Target funding\",\"status\":\""
            + status
            + "\",\"topUpAmount\":{\"target\":{\"currency\":\"USD\",\"value\":5000}},"
            + "\"trigger\":{\"schedule\":{\"type\":\""
            + schedule
            + "\"}}}",
        options,
        HttpMethod.POST,
        null);
  }

  @Test
  public void testListsTopUpsWithoutSendingUnsetQueryParameters() throws Exception {
    Client client = createMockClientFromResponse("{\"recurringTopUps\":[],\"link\":{}}");

    RecurringTopUpsResult response =
        new RecurringTopUpsApi(client).getRecurringTopUps(BALANCE_ACCOUNT_ID);

    assertEquals(0, response.getRecurringTopUps().size());
    assertRequest(client, COLLECTION_URL, null, null, HttpMethod.GET, Map.of());
  }

  @ParameterizedTest
  @MethodSource("paginationParameters")
  public void testListsTopUpsWithIndependentPaginationOptions(
      Integer limit, String cursor, Map<String, String> query) throws Exception {
    Client client = createMockClientFromFile("mocks/balancePlatform/RecurringTopUpsResult.json");
    RequestOptions options = new RequestOptions().idempotencyKey("list-top-ups");

    RecurringTopUpsResult response =
        new RecurringTopUpsApi(client)
            .getRecurringTopUps(BALANCE_ACCOUNT_ID, limit, cursor, options);

    assertRequest(client, COLLECTION_URL, null, options, HttpMethod.GET, query);
    assertEquals(1, response.getRecurringTopUps().size());
    RecurringTopUp topUp = response.getRecurringTopUps().get(0);
    assertEquals(TOP_UP_ID, topUp.getId());
    assertEquals(RecurringTopUp.StatusEnum.INACTIVE, topUp.getStatus());
    assertEquals(2000L, topUp.getTopUpAmount().getTarget().getValue());
    assertEquals("EUR", topUp.getTopUpAmount().getTarget().getCurrency());
    assertNull(topUp.getTopUpAmount().getFixed());
    assertEquals(ScheduleType.MONTHLY, topUp.getTrigger().getSchedule().getType());
    assertEquals(0L, topUp.getTrigger().getThreshold().getValue());
    assertEquals(COLLECTION_URL + "?cursor=next", response.getLink().getNext().getHref());
    assertEquals(COLLECTION_URL + "?cursor=previous", response.getLink().getPrevious().getHref());
  }

  static Stream<Arguments> paginationParameters() {
    return Stream.of(
        Arguments.of(null, null, Map.of()),
        Arguments.of(1, null, Map.of("limit", "1")),
        Arguments.of(null, "next+/=", Map.of("cursor", "next+/=")),
        Arguments.of(100, "next", Map.of("limit", "100", "cursor", "next")));
  }

  @Test
  public void testUpdatesOnlyTheProvidedDescription() throws Exception {
    Client client =
        createMockClientFromResponse(
            getFileContents("mocks/balancePlatform/RecurringTopUp.json")
                .replace("Daily account funding", "Updated funding"));

    RecurringTopUp response =
        new RecurringTopUpsApi(client)
            .updateRecurringTopUps(
                BALANCE_ACCOUNT_ID,
                TOP_UP_ID,
                new RecurringTopUpUpdate().description("Updated funding"));

    assertRequest(
        client,
        COLLECTION_URL + "/" + TOP_UP_ID,
        "{\"description\":\"Updated funding\"}",
        null,
        HttpMethod.PATCH,
        null);
    assertEquals(TOP_UP_ID, response.getId());
    assertEquals("Updated funding", response.getDescription());
  }

  @Test
  public void testUpdatesNestedAmountsAndTriggersAndClearsThePreviousFixedAmount()
      throws Exception {
    Client client = createMockClientFromFile("mocks/balancePlatform/RecurringTopUp.json");
    RequestOptions options = new RequestOptions().idempotencyKey("update-top-up");
    RecurringTopUpUpdate request =
        new RecurringTopUpUpdate()
            .referenceForBeneficiary(null)
            .status(RecurringTopUpUpdate.StatusEnum.INACTIVE)
            .topUpAmount(
                new TopUpAmountUpdate()
                    .fixed(null)
                    .target(new AmountUpdate().currency("USD").value(5000L))
                    .includeNullValues(true))
            .trigger(
                new TriggerUpdate()
                    .schedule(new ScheduleUpdate().type(ScheduleType.WEEKLY))
                    .threshold(new AmountUpdate().currency("USD").value(0L)))
            .includeNullValues(true);

    new RecurringTopUpsApi(client)
        .updateRecurringTopUps(BALANCE_ACCOUNT_ID, TOP_UP_ID, request, options);

    assertRequest(
        client,
        COLLECTION_URL + "/" + TOP_UP_ID,
        "{\"referenceForBeneficiary\":null,\"status\":\"inactive\","
            + "\"topUpAmount\":{\"fixed\":null,\"target\":{\"currency\":\"USD\",\"value\":5000}},"
            + "\"trigger\":{\"schedule\":{\"type\":\"weekly\"},"
            + "\"threshold\":{\"currency\":\"USD\",\"value\":0}}}",
        options,
        HttpMethod.PATCH,
        null);
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  public void testDeletesTopUpsWithAnEmptyResponse(boolean withOptions) throws Exception {
    Client client = createMockClientFromResponse("");
    RequestOptions options =
        withOptions ? new RequestOptions().idempotencyKey("delete-top-up") : null;
    RecurringTopUpsApi service = new RecurringTopUpsApi(client);

    if (withOptions) {
      service.deleteRecurringTopUp(BALANCE_ACCOUNT_ID, TOP_UP_ID, options);
    } else {
      service.deleteRecurringTopUp(BALANCE_ACCOUNT_ID, TOP_UP_ID);
    }

    assertRequest(client, COLLECTION_URL + "/" + TOP_UP_ID, null, options, HttpMethod.DELETE, null);
  }

  @Test
  public void testRejectsMissingBalanceAccountIdsBeforeMakingAnyRequest() {
    Client client = createMockClientFromResponse("{}");
    RecurringTopUpsApi service = new RecurringTopUpsApi(client);

    assertThrows(
        IllegalArgumentException.class,
        () -> service.createRecurringTopUp(null, new CreateRecurringTopUp()));
    assertThrows(IllegalArgumentException.class, () -> service.getRecurringTopUps(null));
    assertThrows(
        IllegalArgumentException.class,
        () -> service.updateRecurringTopUps(null, TOP_UP_ID, new RecurringTopUpUpdate()));
    assertThrows(
        IllegalArgumentException.class, () -> service.deleteRecurringTopUp(null, TOP_UP_ID));
    verifyNoInteractions(client.getHttpClient());
  }

  @Test
  public void testRejectsMissingTopUpIdsBeforeMakingAnyRequest() {
    Client client = createMockClientFromResponse("{}");
    RecurringTopUpsApi service = new RecurringTopUpsApi(client);

    assertThrows(
        IllegalArgumentException.class,
        () -> service.updateRecurringTopUps(BALANCE_ACCOUNT_ID, null, new RecurringTopUpUpdate()));
    assertThrows(
        IllegalArgumentException.class,
        () -> service.deleteRecurringTopUp(BALANCE_ACCOUNT_ID, null));
    verifyNoInteractions(client.getHttpClient());
  }

  @ParameterizedTest
  @CsvSource({
    "TEST,https://balanceplatform-api-test.adyen.com/bcl/v2",
    "LIVE,https://balanceplatform-api-live.adyen.com/bcl/v2"
  })
  public void testSelectsTheConfiguredEnvironment(Environment environment, String baseUrl)
      throws Exception {
    Client client = createMockClientFromResponse("{\"recurringTopUps\":[],\"link\":{}}");
    client.getConfig().environment(environment);

    new RecurringTopUpsApi(client).getRecurringTopUps(BALANCE_ACCOUNT_ID);

    assertRequest(
        client,
        baseUrl + "/balanceAccounts/" + BALANCE_ACCOUNT_ID + "/recurringTopUps",
        null,
        null,
        HttpMethod.GET,
        Map.of());
  }

  @Test
  public void testSupportsACustomBaseUrl() throws Exception {
    Client client = createMockClientFromResponse("{\"recurringTopUps\":[],\"link\":{}}");

    new RecurringTopUpsApi(client, "https://example.test/bcl/v2")
        .getRecurringTopUps(BALANCE_ACCOUNT_ID);

    assertRequest(
        client,
        "https://example.test/bcl/v2/balanceAccounts/" + BALANCE_ACCOUNT_ID + "/recurringTopUps",
        null,
        null,
        HttpMethod.GET,
        Map.of());
  }

  private void assertRequest(
      Client client,
      String url,
      String expectedBody,
      RequestOptions options,
      HttpMethod method,
      Map<String, String> query)
      throws Exception {
    ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
    verify(client.getHttpClient())
        .request(
            eq(url),
            body.capture(),
            eq(client.getConfig()),
            eq(false),
            eq(options),
            eq(method),
            eq(query));
    if (expectedBody == null) {
      assertNull(body.getValue());
    } else {
      assertEquals(MAPPER.readTree(expectedBody), MAPPER.readTree(body.getValue()));
    }
  }
}
