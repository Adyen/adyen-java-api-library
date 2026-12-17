/*
 * Adyen Java API Library
 *
 * Copyright (c) 2026 Adyen B.V.
 * This file is open source and available under the MIT license.
 * See the LICENSE file for more info.
 */
package com.adyen;

import com.fasterxml.jackson.core.JsonLocation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Typed integration-test configuration read from a single JSON document.
 *
 * <p>The document is taken from the ADYEN_API_LIBRARIES_INTEGRATION_TEST_CONFIG environment
 * variable or, when that variable is absent or blank, from the /test-config.json classpath
 * resource. Each field is validated when read so a run only needs the fields its tests use; unknown
 * fields are ignored so the document can grow over time.
 */
final class IntegrationTestConfiguration {

  private static final String ENVIRONMENT_VARIABLE_NAME =
      "ADYEN_API_LIBRARIES_INTEGRATION_TEST_CONFIG";
  private static final String CONFIGURATION_RESOURCE = "/test-config.json";
  private static final ObjectMapper JSON_MAPPER = new ObjectMapper();
  private static final List<String> FIELDS =
      List.of(
          "company",
          "merchantAccount",
          "balancePlatform",
          "apiKey",
          "lemApiKey",
          "bclApiKey",
          "givingCampaignId",
          "legalEntityId",
          "businessLineId",
          "documentId",
          "accountHolderId",
          "balanceAccountId",
          "cloudDeviceId");

  private final Map<String, String> values;

  private IntegrationTestConfiguration(JsonNode root) {
    Map<String, String> configuredValues = new HashMap<>();
    for (String field : FIELDS) {
      JsonNode node = root.get(field);
      if (node != null && node.isTextual()) {
        String value = node.asText().trim();
        if (!value.isEmpty()) {
          configuredValues.put(field, value);
        }
      }
    }
    this.values = Collections.unmodifiableMap(configuredValues);
  }

  /** Loads the test configuration */
  static IntegrationTestConfiguration load() {
    return load(
        System.getenv(ENVIRONMENT_VARIABLE_NAME),
        () -> IntegrationTestConfiguration.class.getResourceAsStream(CONFIGURATION_RESOURCE));
  }

  /** Loads the configuration from an environment variable, fallback to local file */
  static IntegrationTestConfiguration load(
      String environmentValue, Supplier<InputStream> configurationResource) {
    if (environmentValue != null && !environmentValue.isBlank()) {
      return fromJson(environmentValue.trim());
    }
    try (InputStream resource = configurationResource.get()) {
      if (resource == null) {
        throw missingConfigurationException();
      }
      return fromJson(new String(resource.readAllBytes(), StandardCharsets.UTF_8));
    } catch (IOException exception) {
      throw new IllegalStateException(
          "Failed to read the integration test configuration resource " + CONFIGURATION_RESOURCE,
          exception);
    }
  }

  /** Parses and validates the configuration JSON. */
  static IntegrationTestConfiguration fromJson(String json) {
    JsonNode root;
    try {
      root = JSON_MAPPER.readTree(json);
    } catch (JsonProcessingException exception) {
      // The exception message can echo the raw JSON, so only the position is reported.
      JsonLocation location = exception.getLocation();
      String position =
          location == null
              ? ""
              : " at line " + location.getLineNr() + ", column " + location.getColumnNr();
      throw new IllegalStateException(
          "Failed to parse the integration test configuration JSON" + position);
    }
    if (root == null || !root.isObject()) {
      throw new IllegalStateException(
          "The integration test configuration must be a JSON object with string fields");
    }
    return new IntegrationTestConfiguration(root);
  }

  /**
   * Returns the trimmed value for the given configuration field, or throws if it was missing,
   * blank, or not a JSON string.
   */
  private String getRequiredValue(String field) {
    String value = values.get(field);
    if (value == null) {
      throw new IllegalStateException(
          "Invalid integration test configuration: "
              + field
              + " must be a non-blank JSON string in the "
              + ENVIRONMENT_VARIABLE_NAME
              + " environment variable or in "
              + CONFIGURATION_RESOURCE);
    }
    return value;
  }

  private static IllegalStateException missingConfigurationException() {
    return new IllegalStateException(
        "Integration test configuration not found. Provide the JSON document through the "
            + ENVIRONMENT_VARIABLE_NAME
            + " environment variable, or copy src/integration-test/resources/test-config.example.json "
            + "to src/integration-test/resources/test-config.json and complete its values");
  }

  String getCompany() {
    return getRequiredValue("company");
  }

  String getMerchantAccount() {
    return getRequiredValue("merchantAccount");
  }

  String getBalancePlatform() {
    return getRequiredValue("balancePlatform");
  }

  String getApiKey() {
    return getRequiredValue("apiKey");
  }

  String getLemApiKey() {
    return getRequiredValue("lemApiKey");
  }

  String getBclApiKey() {
    return getRequiredValue("bclApiKey");
  }

  String getGivingCampaignId() {
    return getRequiredValue("givingCampaignId");
  }

  String getLegalEntityId() {
    return getRequiredValue("legalEntityId");
  }

  String getBusinessLineId() {
    return getRequiredValue("businessLineId");
  }

  String getDocumentId() {
    return getRequiredValue("documentId");
  }

  String getAccountHolderId() {
    return getRequiredValue("accountHolderId");
  }

  String getBalanceAccountId() {
    return getRequiredValue("balanceAccountId");
  }

  String getCloudDeviceId() {
    return getRequiredValue("cloudDeviceId");
  }
}
