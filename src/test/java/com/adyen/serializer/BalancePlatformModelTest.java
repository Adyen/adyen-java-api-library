package com.adyen.serializer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.adyen.model.balanceplatform.BalanceAccountConfigurationUpdate;
import com.adyen.model.balanceplatform.BalancePlatformConfiguration;
import com.adyen.model.balanceplatform.MandateUpdate;
import com.adyen.model.balanceplatform.TransactionRule;
import com.adyen.model.balanceplatform.TransactionRuleInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class BalancePlatformModelTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test
  public void testPreservesTypedNullablePayoutFieldsIncludingFalseZeroAndLongAmounts()
      throws Exception {
    BalanceAccountConfigurationUpdate request =
        new BalanceAccountConfigurationUpdate()
            .description("Payout")
            .enabled(false)
            .frequencyValue(0)
            .maxPayoutAmount(Long.MAX_VALUE)
            .minPayoutAmount(0L)
            .reference("payout-1")
            .referenceForBeneficiary("PAYOUT1")
            .retainedAmount(2147483648L);
    String json =
        "{\"description\":\"Payout\",\"enabled\":false,\"frequencyValue\":0,"
            + "\"maxPayoutAmount\":9223372036854775807,\"minPayoutAmount\":0,"
            + "\"reference\":\"payout-1\",\"referenceForBeneficiary\":\"PAYOUT1\","
            + "\"retainedAmount\":2147483648}";
    assertJsonEquals(json, request.toJson());

    BalanceAccountConfigurationUpdate parsed = BalanceAccountConfigurationUpdate.fromJson(json);
    assertEquals("Payout", parsed.getDescription());
    assertEquals(Boolean.FALSE, parsed.getEnabled());
    assertEquals(Integer.valueOf(0), parsed.getFrequencyValue());
    assertEquals(Long.valueOf(Long.MAX_VALUE), parsed.getMaxPayoutAmount());
    assertEquals(Long.valueOf(0L), parsed.getMinPayoutAmount());
    assertEquals("payout-1", parsed.getReference());
    assertEquals("PAYOUT1", parsed.getReferenceForBeneficiary());
    assertEquals(Long.valueOf(2147483648L), parsed.getRetainedAmount());
    assertJsonEquals(
        "{}", new BalanceAccountConfigurationUpdate().includeNullValues(true).toJson());

    request.setDescription(null);
    request.setEnabled(null);
    request.setFrequencyValue(null);
    request.setMaxPayoutAmount(null);
    request.setMinPayoutAmount(null);
    request.setReference(null);
    request.setReferenceForBeneficiary(null);
    request.setRetainedAmount(null);
    assertJsonEquals("{}", request.toJson());
    assertJsonEquals(
        "{\"description\":null,\"enabled\":null,\"frequencyValue\":null,"
            + "\"maxPayoutAmount\":null,\"minPayoutAmount\":null,\"reference\":null,"
            + "\"referenceForBeneficiary\":null,\"retainedAmount\":null}",
        request.includeNullValues(true).toJson());
  }

  @Test
  public void testPreservesAStringMandateInstrumentAndAllowsExplicitClearing() throws Exception {
    String json = "{\"paymentInstrumentId\":\"PI000000000000000000000001\"}";
    MandateUpdate request = new MandateUpdate().paymentInstrumentId("PI000000000000000000000001");

    assertJsonEquals(json, request.toJson());
    assertEquals(
        "PI000000000000000000000001", MandateUpdate.fromJson(json).getPaymentInstrumentId());
    assertJsonEquals("{}", new MandateUpdate().includeNullValues(true).toJson());

    request.setPaymentInstrumentId(null);
    assertJsonEquals("{}", request.toJson());
    assertJsonEquals("{\"paymentInstrumentId\":null}", request.includeNullValues(true).toJson());
  }

  @ParameterizedTest
  @ValueSource(strings = {"00:00:00", "11:30:00", "23:59:59"})
  public void testRepresentsUserSettlementTimeAsAStringWithoutRequiringATimeZone(String time)
      throws Exception {
    String json = "{\"userSettlementTime\":\"" + time + "\"}";
    BalancePlatformConfiguration parsed = BalancePlatformConfiguration.fromJson(json);

    assertEquals(time, parsed.getUserSettlementTime());
    assertNull(parsed.getUserSettlementTimeZone());
    assertJsonEquals(json, new BalancePlatformConfiguration().userSettlementTime(time).toJson());
    parsed.setUserSettlementTime(time);
    assertJsonEquals(json, parsed.toJson());
  }

  @Test
  public void testDistinguishesOmittedRuleOverridesFromExplicitlyClearedOverrides()
      throws Exception {
    TransactionRuleInfo info = new TransactionRuleInfo().overridesRule("TR_BASE");
    assertEquals("TR_BASE", info.getOverridesRule());
    assertJsonEquals("{\"overridesRule\":\"TR_BASE\"}", info.toJson());
    assertJsonEquals("{}", new TransactionRuleInfo().includeNullValues(true).toJson());
    info.setOverridesRule(null);
    assertJsonEquals("{}", info.toJson());
    assertJsonEquals("{\"overridesRule\":null}", info.includeNullValues(true).toJson());

    TransactionRule rule = new TransactionRule().overridesRule("TR_BASE");
    assertJsonEquals("{\"overridesRule\":\"TR_BASE\"}", rule.toJson());
    assertJsonEquals("{}", new TransactionRule().includeNullValues(true).toJson());
    rule.setOverridesRule(null);
    assertJsonEquals("{}", rule.toJson());
    assertJsonEquals("{\"overridesRule\":null}", rule.includeNullValues(true).toJson());
  }

  private void assertJsonEquals(String expected, String actual) throws Exception {
    assertEquals(MAPPER.readTree(expected), MAPPER.readTree(actual));
  }
}
