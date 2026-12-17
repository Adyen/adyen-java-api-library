/*
 * Adyen Java API Library
 *
 * Copyright (c) 2026 Adyen B.V.
 * This file is open source and available under the MIT license.
 * See the LICENSE file for more info.
 */
package com.adyen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Offline validation of the typed integration-test configuration. */
class IntegrationTestConfigurationTest {

  static Stream<Arguments> fieldAccessors() {
    return Stream.of(
        Arguments.of(
            "company",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getCompany),
        Arguments.of(
            "merchantAccount",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getMerchantAccount),
        Arguments.of(
            "balancePlatform",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getBalancePlatform),
        Arguments.of(
            "apiKey",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getApiKey),
        Arguments.of(
            "lemApiKey",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getLemApiKey),
        Arguments.of(
            "bclApiKey",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getBclApiKey),
        Arguments.of(
            "givingCampaignId",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getGivingCampaignId),
        Arguments.of(
            "legalEntityId",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getLegalEntityId),
        Arguments.of(
            "businessLineId",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getBusinessLineId),
        Arguments.of(
            "documentId",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getDocumentId),
        Arguments.of(
            "accountHolderId",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getAccountHolderId),
        Arguments.of(
            "balanceAccountId",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getBalanceAccountId),
        Arguments.of(
            "cloudDeviceId",
            (Function<IntegrationTestConfiguration, String>)
                IntegrationTestConfiguration::getCloudDeviceId));
  }

  @Test
  public void shouldLoadEveryTypedFieldFromValidJson() {
    IntegrationTestConfiguration configuration =
        IntegrationTestConfiguration.fromJson(configurationJson(Collections.emptyMap()));

    assertEquals("TestCompany", configuration.getCompany());
    assertEquals("TestMerchantAccount", configuration.getMerchantAccount());
    assertEquals("TestBalancePlatform", configuration.getBalancePlatform());
    assertEquals("TestPspApiKey", configuration.getApiKey());
    assertEquals("TestLemApiKey", configuration.getLemApiKey());
    assertEquals("TestBclApiKey", configuration.getBclApiKey());
    assertEquals("TestGivingCampaignId", configuration.getGivingCampaignId());
    assertEquals("TestLegalEntityId", configuration.getLegalEntityId());
    assertEquals("TestBusinessLineId", configuration.getBusinessLineId());
    assertEquals("TestDocumentId", configuration.getDocumentId());
    assertEquals("TestAccountHolderId", configuration.getAccountHolderId());
    assertEquals("TestBalanceAccountId", configuration.getBalanceAccountId());
    assertEquals("TestCloudDeviceId", configuration.getCloudDeviceId());
  }

  @Test
  public void shouldTrimSurroundingWhitespaceFromValues() {
    String json = configurationJson(Collections.singletonMap("company", "  TestCompany  "));

    assertEquals("TestCompany", IntegrationTestConfiguration.fromJson(json).getCompany());
  }

  @Test
  public void shouldIgnoreUnknownFieldsForForwardCompatibility() {
    String json = configurationJson(Collections.singletonMap("futureField", "FutureValue"));

    assertEquals("TestCompany", IntegrationTestConfiguration.fromJson(json).getCompany());
  }

  @Test
  public void shouldRejectMalformedJson() {
    IllegalStateException exception =
        assertThrows(IllegalStateException.class, () -> IntegrationTestConfiguration.fromJson("{"));

    assertTrue(
        exception.getMessage().contains("Failed to parse the integration test configuration"),
        exception.getMessage());
  }

  @Test
  public void shouldRejectJsonWhoseRootIsNotAnObject() {
    assertThrows(
        IllegalStateException.class,
        () -> IntegrationTestConfiguration.fromJson("[\"TestCompany\"]"));
    assertThrows(
        IllegalStateException.class,
        () -> IntegrationTestConfiguration.fromJson("\"TestCompany\""));
  }

  @Test
  public void shouldAllowPartialConfigurationWithOnlyUsedFields() {
    IntegrationTestConfiguration configuration =
        IntegrationTestConfiguration.fromJson(
            "{\"apiKey\":\"TestPspApiKey\",\"merchantAccount\":\"TestMerchantAccount\"}");

    assertEquals("TestPspApiKey", configuration.getApiKey());
    assertEquals("TestMerchantAccount", configuration.getMerchantAccount());
  }

  @ParameterizedTest(name = "should reject reading missing field {0}")
  @MethodSource("fieldAccessors")
  public void shouldRejectReadingMissingField(
      String field, Function<IntegrationTestConfiguration, String> accessor) {
    IntegrationTestConfiguration configuration =
        IntegrationTestConfiguration.fromJson(
            configurationJson(Collections.singletonMap(field, null)));

    assertThrowsWithFieldListing(() -> accessor.apply(configuration), field);
  }

  @ParameterizedTest(name = "should reject reading blank field {0}")
  @MethodSource("fieldAccessors")
  public void shouldRejectReadingBlankField(
      String field, Function<IntegrationTestConfiguration, String> accessor) {
    IntegrationTestConfiguration configuration =
        IntegrationTestConfiguration.fromJson(
            configurationJson(Collections.singletonMap(field, "   ")));

    assertThrowsWithFieldListing(() -> accessor.apply(configuration), field);
  }

  @Test
  public void shouldRejectReadingNonStringFieldValue() {
    IntegrationTestConfiguration configuration =
        IntegrationTestConfiguration.fromJson(
            configurationJson(Collections.singletonMap("company", 12345)));

    assertEquals("TestPspApiKey", configuration.getApiKey());
    assertThrowsWithFieldListing(configuration::getCompany, "company");
  }

  @Test
  public void shouldPreferTheEnvironmentVariableOverTheResource() {
    String environmentJson =
        configurationJson(Collections.singletonMap("company", "CompanyFromEnvironment"));

    IntegrationTestConfiguration configuration =
        IntegrationTestConfiguration.load(
            environmentJson,
            resourceSupplier(
                configurationJson(Collections.singletonMap("company", "CompanyFromResource"))));

    assertEquals("CompanyFromEnvironment", configuration.getCompany());
  }

  @Test
  public void shouldNotFallBackToResourceForFieldsOmittedFromEnvironmentVariable() {
    IntegrationTestConfiguration configuration =
        IntegrationTestConfiguration.load(
            "{\"apiKey\":\"TestPspApiKey\"}",
            () -> fail("The classpath resource must not be read when the env var is set"));

    assertEquals("TestPspApiKey", configuration.getApiKey());
    assertThrowsWithFieldListing(configuration::getMerchantAccount, "merchantAccount");
  }

  @Test
  public void shouldFallBackToTheResourceWhenTheEnvironmentVariableIsBlank() {
    Supplier<InputStream> resource =
        resourceSupplier(
            configurationJson(Collections.singletonMap("company", "CompanyFromResource")));

    IntegrationTestConfiguration configuration = IntegrationTestConfiguration.load("   ", resource);

    assertEquals("CompanyFromResource", configuration.getCompany());
  }

  @Test
  public void shouldFailWithGuidanceWhenNoConfigurationSourceIsAvailable() {
    IllegalStateException exception =
        assertThrows(
            IllegalStateException.class, () -> IntegrationTestConfiguration.load(null, () -> null));

    assertTrue(
        exception.getMessage().contains("ADYEN_API_LIBRARIES_INTEGRATION_TEST_CONFIG"),
        exception.getMessage());
    assertTrue(exception.getMessage().contains("test-config.json"), exception.getMessage());
  }

  private static void assertThrowsWithFieldListing(Runnable action, String field) {
    IllegalStateException exception = assertThrows(IllegalStateException.class, action::run);

    assertTrue(
        exception.getMessage().contains(field),
        "Expected the error to list the field '" + field + "' but was: " + exception.getMessage());
  }

  private static Supplier<InputStream> resourceSupplier(String json) {
    return () -> new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
  }

  private static String configurationJson(Map<String, ?> overrides) {
    Map<String, Object> values = new LinkedHashMap<>();
    values.put("company", "TestCompany");
    values.put("merchantAccount", "TestMerchantAccount");
    values.put("balancePlatform", "TestBalancePlatform");
    values.put("apiKey", "TestPspApiKey");
    values.put("lemApiKey", "TestLemApiKey");
    values.put("bclApiKey", "TestBclApiKey");
    values.put("givingCampaignId", "TestGivingCampaignId");
    values.put("legalEntityId", "TestLegalEntityId");
    values.put("businessLineId", "TestBusinessLineId");
    values.put("documentId", "TestDocumentId");
    values.put("accountHolderId", "TestAccountHolderId");
    values.put("balanceAccountId", "TestBalanceAccountId");
    values.put("cloudDeviceId", "TestCloudDeviceId");
    overrides.forEach(
        (field, value) -> {
          if (value == null) {
            values.remove(field);
          } else {
            values.put(field, value);
          }
        });
    try {
      return new ObjectMapper().writeValueAsString(values);
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException(
          "Failed to build the configuration JSON for the test", exception);
    }
  }
}
