package com.adyen.httpclient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import java.util.Collections;
import org.apache.hc.core5.http.message.BasicClassicHttpResponse;
import org.junit.jupiter.api.Test;

public class AdyenResponseHandlerTest {

  @Test
  public void testRepeatedHeaderKeepsAllValues() throws Exception {
    BasicClassicHttpResponse httpResponse = new BasicClassicHttpResponse(422);
    httpResponse.addHeader("Set-Cookie", "a=1");
    httpResponse.addHeader("Set-Cookie", "b=2");
    httpResponse.addHeader("Content-Type", "application/json");

    AdyenResponse response = new AdyenResponseHandler().handleResponse(httpResponse);

    assertEquals(Arrays.asList("a=1", "b=2"), response.getHeaders().get("Set-Cookie"));
    assertEquals(
        Collections.singletonList("application/json"), response.getHeaders().get("Content-Type"));
  }

  @Test
  public void testHeaderLookupIgnoresCase() throws Exception {
    BasicClassicHttpResponse httpResponse = new BasicClassicHttpResponse(200);
    httpResponse.addHeader("content-type", "application/json");
    httpResponse.addHeader("Set-Cookie", "a=1");
    httpResponse.addHeader("set-cookie", "b=2");

    AdyenResponse response = new AdyenResponseHandler().handleResponse(httpResponse);

    assertEquals(
        Collections.singletonList("application/json"), response.getHeaders().get("Content-Type"));
    assertEquals(Arrays.asList("a=1", "b=2"), response.getHeaders().get("SET-COOKIE"));
    assertNull(response.getHeaders().get(null));
  }
}
