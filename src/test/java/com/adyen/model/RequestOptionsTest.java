package com.adyen.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import org.junit.jupiter.api.Test;

public class RequestOptionsTest {

  @Test
  public void toStringDoesNotExposeSensitiveValues() {
    HashMap<String, String> headers = new HashMap<>();
    headers.put("Authorization", "Bearer secret-token");
    headers.put("X-Correlation-Id", "order-123");
    RequestOptions requestOptions =
        new RequestOptions()
            .idempotencyKey("payment-123")
            .requestedVerificationCodeHeader("123456")
            .wwwAuthenticateHeader("Basic authentication-secret")
            .additionalServiceHeaders(headers);

    String value = requestOptions.toString();

    assertTrue(value.contains("idempotencyKeyPresent=true"));
    assertTrue(value.contains("requestedVerificationCodeHeaderPresent=true"));
    assertTrue(value.contains("wwwAuthenticateHeaderPresent=true"));
    assertTrue(value.contains("Authorization"));
    assertTrue(value.contains("X-Correlation-Id"));
    assertFalse(value.contains("payment-123"));
    assertFalse(value.contains("123456"));
    assertFalse(value.contains("Basic authentication-secret"));
    assertFalse(value.contains("Bearer secret-token"));
    assertFalse(value.contains("order-123"));
  }

  @Test
  public void toStringMarksNullAndEmptyValuesAsNotPresent() {
    String expected =
        "RequestOptions{"
            + "idempotencyKeyPresent=false"
            + ", requestedVerificationCodeHeaderPresent=false"
            + ", wwwAuthenticateHeaderPresent=false"
            + ", additionalServiceHeaderNames=[]"
            + '}';
    RequestOptions requestOptionsWithEmptyValues =
        new RequestOptions()
            .idempotencyKey("")
            .requestedVerificationCodeHeader("")
            .wwwAuthenticateHeader("");

    assertEquals(expected, new RequestOptions().toString());
    assertEquals(expected, requestOptionsWithEmptyValues.toString());
  }

  @Test
  public void toStringDoesNotModifyAdditionalHeaders() {
    HashMap<String, String> headers = new HashMap<>();
    headers.put("Authorization", "Bearer secret-token");
    HashMap<String, String> expectedHeaders = new HashMap<>(headers);
    RequestOptions requestOptions = new RequestOptions().additionalServiceHeaders(headers);

    requestOptions.toString();

    assertEquals(expectedHeaders, requestOptions.getAdditionalServiceHeaders());
  }
}
