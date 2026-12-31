package com.adyen.serializer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.adyen.BaseTest;
import com.adyen.model.balanceplatform.AmountDTO;
import com.adyen.model.balanceplatform.AmountUpdate;
import com.adyen.model.balanceplatform.CreateRecurringTopUp;
import com.adyen.model.balanceplatform.RecurringTopUp;
import com.adyen.model.balanceplatform.RecurringTopUpUpdate;
import com.adyen.model.balanceplatform.RecurringTopUpsResult;
import com.adyen.model.balanceplatform.Schedule;
import com.adyen.model.balanceplatform.ScheduleUpdate;
import com.adyen.model.balanceplatform.TopUpAmountUpdate;
import com.adyen.model.balanceplatform.TriggerUpdate;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class RecurringTopUpModelTest extends BaseTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test
  public void testDistinguishesUntouchedFieldsFromExplicitlyClearedTopUpFields() throws Exception {
    RecurringTopUpUpdate update = new RecurringTopUpUpdate().includeNullValues(true);
    assertJsonEquals("{}", update.toJson());

    update.setDescription(null);
    update.setReferenceForBeneficiary(null);
    update.setStatus(null);
    update.setTopUpAmount(null);
    update.setTrigger(null);
    String cleared =
        "{\"description\":null,\"referenceForBeneficiary\":null,\"status\":null,"
            + "\"topUpAmount\":null,\"trigger\":null}";
    assertJsonEquals(cleared, update.toJson());
    assertJsonEquals(
        cleared, RecurringTopUpUpdate.fromJson(cleared).includeNullValues(true).toJson());

    update.setIncludeNullValues(false);
    assertJsonEquals("{}", update.toJson());
  }

  @ParameterizedTest
  @ValueSource(strings = {"active", "inactive"})
  public void testCreateRecurringTopUpStatusRoundTrip(String status) throws Exception {
    String json = "{\"status\":\"" + status + "\"}";

    assertJsonEquals(json, CreateRecurringTopUp.fromJson(json).toJson());
  }

  @ParameterizedTest
  @ValueSource(strings = {"active", "inactive"})
  public void testRecurringTopUpStatusRoundTrip(String status) throws Exception {
    String json = "{\"status\":\"" + status + "\"}";

    assertJsonEquals(json, RecurringTopUp.fromJson(json).toJson());
  }

  @ParameterizedTest
  @ValueSource(strings = {"active", "inactive"})
  public void testRecurringTopUpUpdateStatusRoundTrip(String status) throws Exception {
    String json = "{\"status\":\"" + status + "\"}";

    assertJsonEquals(json, RecurringTopUpUpdate.fromJson(json).toJson());
  }

  @ParameterizedTest
  @ValueSource(strings = {"weekdays", "weekly", "monthly"})
  public void testScheduleTypeRoundTrip(String type) throws Exception {
    String json = "{\"type\":\"" + type + "\"}";

    assertJsonEquals(json, Schedule.fromJson(json).toJson());
  }

  @ParameterizedTest
  @ValueSource(strings = {"weekdays", "weekly", "monthly"})
  public void testScheduleUpdateTypeRoundTrip(String type) throws Exception {
    String json = "{\"type\":\"" + type + "\"}";

    assertJsonEquals(json, ScheduleUpdate.fromJson(json).toJson());
  }

  @ParameterizedTest
  @ValueSource(longs = {0L, 2147483648L, Long.MAX_VALUE})
  public void testAmountDTORoundTrip(long value) throws Exception {
    String json = "{\"currency\":\"EUR\",\"value\":" + value + "}";

    assertJsonEquals(json, AmountDTO.fromJson(json).toJson());
  }

  @ParameterizedTest
  @ValueSource(longs = {0L, 2147483648L, Long.MAX_VALUE})
  public void testAmountUpdateRoundTrip(long value) throws Exception {
    String json = "{\"currency\":\"EUR\",\"value\":" + value + "}";

    assertJsonEquals(json, AmountUpdate.fromJson(json).toJson());
  }

  @Test
  public void testClearsSelectedNestedFieldsWithoutAddingUntouchedFields() throws Exception {
    RecurringTopUpUpdate update =
        new RecurringTopUpUpdate()
            .topUpAmount(
                new TopUpAmountUpdate()
                    .fixed(new AmountUpdate().currency(null).value(null).includeNullValues(true))
                    .target(null)
                    .includeNullValues(true))
            .trigger(
                new TriggerUpdate()
                    .schedule(new ScheduleUpdate().type(null).includeNullValues(true))
                    .threshold(null)
                    .includeNullValues(true));

    assertJsonEquals(
        "{\"topUpAmount\":{\"fixed\":{\"currency\":null,\"value\":null},\"target\":null},"
            + "\"trigger\":{\"schedule\":{\"type\":null},\"threshold\":null}}",
        update.toJson());
    assertJsonEquals("{}", new AmountUpdate().includeNullValues(true).toJson());
    assertJsonEquals("{}", new ScheduleUpdate().includeNullValues(true).toJson());
    assertJsonEquals("{}", new TopUpAmountUpdate().includeNullValues(true).toJson());
    assertJsonEquals("{}", new TriggerUpdate().includeNullValues(true).toJson());
  }

  @Test
  public void testCreateRecurringTopUpRoundTrip() throws Exception {
    String json = getFileContents("mocks/balancePlatform/CreateRecurringTopUp.json");

    assertJsonEquals(json, CreateRecurringTopUp.fromJson(json).toJson());
  }

  @Test
  public void testRecurringTopUpRoundTrip() throws Exception {
    String json = getFileContents("mocks/balancePlatform/RecurringTopUp.json");

    assertJsonEquals(json, RecurringTopUp.fromJson(json).toJson());
  }

  @Test
  public void testRecurringTopUpsResultRoundTrip() throws Exception {
    String json = getFileContents("mocks/balancePlatform/RecurringTopUpsResult.json");

    assertJsonEquals(json, RecurringTopUpsResult.fromJson(json).toJson());
  }

  private void assertJsonEquals(String expected, String actual) throws Exception {
    assertEquals(MAPPER.readTree(expected), MAPPER.readTree(actual));
  }
}
