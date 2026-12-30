package com.adyen.httpclient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.adyen.BaseTest;
import com.adyen.Client;
import com.adyen.Config;
import com.adyen.constants.ApiConstants;
import com.adyen.enums.Environment;
import com.adyen.enums.Region;
import com.adyen.model.RequestOptions;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import javax.net.ssl.SSLContext;
import org.apache.hc.client5.http.classic.methods.HttpDelete;
import org.apache.hc.client5.http.classic.methods.HttpUriRequestBase;
import org.apache.hc.client5.http.config.Configurable;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.platform.commons.util.ReflectionUtils;
import org.mockito.Mock;

public class ClientTest extends BaseTest {

  @Mock private SSLContext clientCertificateAuthSSLContext;

  @Test
  public void shouldUseTestTerminalEndpointWhenConfigEnvironmentIsMissing() {
    Client client = new Client(new Config());

    assertEquals(
        Client.TERMINAL_API_ENDPOINT_TEST, client.getConfig().getTerminalApiCloudEndpoint());
  }

  @Test
  public void shouldReturnTestEndpointWhenEnvironmentIsNull() {
    Client client = new Client();

    assertEquals(Client.TERMINAL_API_ENDPOINT_TEST, client.retrieveCloudEndpoint(null, null));
  }

  @Test
  public void testConfigTestClient() {
    Config config = new Config();
    config.setEnvironment(Environment.TEST);
    config.setApiKey("Your-X-API-KEY");
    Client client = new Client(config);
    assertEquals(Environment.TEST, client.getConfig().getEnvironment());
  }

  @Test
  public void testConfigLiveClient() {
    Config config =
        new Config()
            .environment(Environment.LIVE)
            .liveEndpointUrlPrefix("myCompany")
            .apiKey("Your-X-API-KEY");
    Client client = new Client(config);
    assertEquals(Environment.LIVE, client.getConfig().getEnvironment());
    assertEquals("myCompany", client.getConfig().getLiveEndpointUrlPrefix());
  }

  @Test
  public void testConstructorConfigLiveClient() {
    Client client = new Client("Your-X-API-KEY", Environment.LIVE, "myCompany");
    assertEquals(Environment.LIVE, client.getConfig().getEnvironment());
    assertEquals("myCompany", client.getConfig().getLiveEndpointUrlPrefix());
  }

  @Test
  public void testConfigLiveClientWithBasicAuth() {
    Client client = new Client("", "", Environment.LIVE, "myCompany");
    assertEquals(Environment.LIVE, client.getConfig().getEnvironment());
    assertEquals("myCompany", client.getConfig().getLiveEndpointUrlPrefix());
    assertNull(client.getConfig().getApiKey());
    assertNull(client.getConfig().getApplicationName());
  }

  @Test
  public void testConfigLiveClientWithBasicAuthAndApplication() {
    Client client = new Client("", "", Environment.LIVE, "myCompany", "myApplication");
    assertEquals(Environment.LIVE, client.getConfig().getEnvironment());
    assertEquals("myCompany", client.getConfig().getLiveEndpointUrlPrefix());
    assertEquals("myApplication", client.getConfig().getApplicationName());
    assertNull(client.getConfig().getApiKey());
  }

  private static Stream<Arguments> provideCloudTestEndpointTestCases() {
    return Stream.of(
        Arguments.of(null, Environment.TEST, "https://terminal-api-test.adyen.com"),
        Arguments.of(Region.EU, Environment.TEST, "https://terminal-api-test.adyen.com"),
        Arguments.of(Region.AU, Environment.TEST, "https://terminal-api-test.adyen.com"),
        Arguments.of(Region.US, Environment.TEST, "https://terminal-api-test.adyen.com"),
        Arguments.of(Region.APSE, Environment.TEST, "https://terminal-api-test.adyen.com"),
        Arguments.of(Region.NEA, Environment.TEST, "https://terminal-api-test.adyen.com"));
  }

  @ParameterizedTest
  @MethodSource("provideCloudTestEndpointTestCases")
  public void testGetCloudEndpointForTestEnvironment(
      Region region, Environment environment, String expectedEndpoint) {
    Config config =
        new Config().environment(environment).terminalApiRegion(region).apiKey("Your-X-API-KEY");
    Client client = new Client(config);

    assertEquals(expectedEndpoint, config.getTerminalApiCloudEndpoint());
  }

  private static Stream<Arguments> provideCloudLiveEndpointTestCases() {
    return Stream.of(
        Arguments.of(null, Environment.LIVE, "https://terminal-api-live.adyen.com"),
        Arguments.of(Region.EU, Environment.LIVE, "https://terminal-api-live.adyen.com"),
        Arguments.of(Region.AU, Environment.LIVE, "https://terminal-api-live-au.adyen.com"),
        Arguments.of(Region.US, Environment.LIVE, "https://terminal-api-live-us.adyen.com"),
        Arguments.of(Region.APSE, Environment.LIVE, "https://terminal-api-live-apse.adyen.com"),
        Arguments.of(Region.NEA, Environment.LIVE, "https://terminal-api-live-nea.adyen.com"));
  }

  @ParameterizedTest
  @MethodSource("provideCloudLiveEndpointTestCases")
  public void testGetCloudEndpointForLiveEnvironment(
      Region region, Environment environment, String expectedEndpoint) {
    Config config =
        new Config().environment(environment).terminalApiRegion(region).apiKey("Your-X-API-KEY");
    Client client = new Client(config);

    assertEquals(expectedEndpoint, config.getTerminalApiCloudEndpoint());
  }

  @Test
  public void testClientCertificateAuth() {
    Client client = new Client(clientCertificateAuthSSLContext, "Your-X-API-KEY");
    assertEquals(Environment.LIVE, client.getConfig().getEnvironment());
  }

  @Test
  public void testRequestOptionsBuilderPattern() {
    HashMap<String, String> map = new HashMap<>();
    map.put("thing", "thing");
    RequestOptions requestOptions =
        new RequestOptions()
            .idempotencyKey("idempotency")
            .requestedVerificationCodeHeader("headers")
            .additionalServiceHeaders(map);
    assertEquals(requestOptions.getAdditionalServiceHeaders(), map);
  }

  @Test
  public void testRequestOptionsAddAdditionalServiceHeader() {
    RequestOptions requestOptions =
        new RequestOptions()
            .addAdditionalServiceHeader("key1", "value1")
            .addAdditionalServiceHeader("key2", "value2")
            .addAdditionalServiceHeader("key3", "value3");
    assertNotNull(requestOptions.getAdditionalServiceHeaders());
    assertEquals(3, requestOptions.getAdditionalServiceHeaders().size());
  }

  @Test
  public void testDefaultRequestConfigTimeoutsAppliedToHttpClient() throws Exception {
    AdyenHttpClient adyenHttpClient = new AdyenHttpClient();
    Config config = new Config();
    config.setConnectionTimeoutMillis(15000);
    config.setReadTimeoutMillis(15000);
    config.setConnectionRequestTimeoutMillis(15000);

    try (CloseableHttpClient httpClient = adyenHttpClient.createCloseableHttpClient(config)) {
      assertInstanceOf(Configurable.class, httpClient);
      RequestConfig defaultConfig = ((Configurable) httpClient).getConfig();
      assertNotNull(defaultConfig);
      assertEquals(15000, defaultConfig.getResponseTimeout().toMilliseconds());
      assertEquals(15000, defaultConfig.getConnectionRequestTimeout().toMilliseconds());
    }
  }

  @Test
  public void testDefaultRequestConfigTimeoutsWithConfigDefaults() throws Exception {
    AdyenHttpClient adyenHttpClient = new AdyenHttpClient();
    Config config = new Config();

    try (CloseableHttpClient httpClient = adyenHttpClient.createCloseableHttpClient(config)) {
      assertInstanceOf(Configurable.class, httpClient);
      RequestConfig defaultConfig = ((Configurable) httpClient).getConfig();
      assertNotNull(defaultConfig);
      assertEquals(
          config.getReadTimeoutMillis(), defaultConfig.getResponseTimeout().toMilliseconds());
      assertEquals(
          config.getConnectionRequestTimeoutMillis(),
          defaultConfig.getConnectionRequestTimeout().toMilliseconds());
    }
  }

  @Test
  public void testInjectedConnectionManagerAppliesDefaultRequestConfig() throws Exception {
    PoolingHttpClientConnectionManager connectionManager =
        mock(PoolingHttpClientConnectionManager.class);
    Config config = new Config();
    config.setReadTimeoutMillis(15000);
    config.setConnectionRequestTimeoutMillis(30000);
    config.setDefaultKeepAliveMillis(40000);

    try (AdyenHttpClient adyenHttpClient = new AdyenHttpClient(connectionManager);
      CloseableHttpClient httpClient = adyenHttpClient.createCloseableHttpClient(config)) {
      assertInstanceOf(Configurable.class, httpClient);
      RequestConfig defaultConfig = ((Configurable) httpClient).getConfig();
      assertNotNull(defaultConfig);
      assertEquals(15000, defaultConfig.getResponseTimeout().toMilliseconds());
      assertEquals(30000, defaultConfig.getConnectionRequestTimeout().toMilliseconds());
    }
  }

  @Test
  public void testInjectedConnectionManagerPreservesPoolLimits() throws Exception {
    PoolingHttpClientConnectionManager connectionManager =
        new PoolingHttpClientConnectionManager();
    connectionManager.setMaxTotal(50);
    connectionManager.setDefaultMaxPerRoute(20);

    try (AdyenHttpClient adyenHttpClient = new AdyenHttpClient(connectionManager);
        CloseableHttpClient httpClient =
            adyenHttpClient.createCloseableHttpClient(new Config())) {
      assertNotNull(httpClient);
      assertEquals(50, connectionManager.getMaxTotal());
      assertEquals(20, connectionManager.getDefaultMaxPerRoute());
    } finally {
      connectionManager.close();
    }
  }

  @Test
  public void testClosingHttpClientDoesNotCloseInjectedConnectionManager() throws Exception {
    PoolingHttpClientConnectionManager connectionManager =
        mock(PoolingHttpClientConnectionManager.class);

    try (AdyenHttpClient adyenHttpClient = new AdyenHttpClient(connectionManager);
        CloseableHttpClient httpClient = adyenHttpClient.createCloseableHttpClient(new Config())) {
      assertNotNull(httpClient);
      adyenHttpClient.close();
    }

    verify(connectionManager, never()).close();
  }

  @Test
  public void testClosingAdyenHttpClientClosesDefaultConnectionManager() throws Exception {
      PoolingHttpClientConnectionManager connManager;
      try (AdyenHttpClient adyenHttpClient = new AdyenHttpClient()) {

        // invoke getOrCreateHttpClient
        Method method = AdyenHttpClient.class.getDeclaredMethod("getOrCreateHttpClient", Config.class);
        CloseableHttpClient httpClient = (CloseableHttpClient) ReflectionUtils.invokeMethod(method, adyenHttpClient, new Config());

        // extract connection 
        Field connManagerField = httpClient.getClass().getDeclaredField("connManager");

        connManager = (PoolingHttpClientConnectionManager) ReflectionUtils.tryToReadFieldValue(connManagerField, httpClient).get();
    }

    assertNotNull(connManager);
    assertEquals(true, connManager.isClosed());
  }

  @Test
  public void testPerRequestConfigIncludesAllTimeouts() throws Exception {
    AdyenHttpClient adyenHttpClient = new AdyenHttpClient();
    Config config = new Config();
    config.setConnectionTimeoutMillis(10000);
    config.setReadTimeoutMillis(20000);
    config.setConnectionRequestTimeoutMillis(30000);
    config.setDefaultKeepAliveMillis(40000);

    HttpUriRequestBase request =
        adyenHttpClient.createRequest(
            "https://checkout-test.adyen.com/v68/payments",
            "{}",
            config,
            true,
            null,
            ApiConstants.HttpMethod.POST,
            Map.of());

    RequestConfig requestConfig = request.getConfig();
    assertNotNull(requestConfig);
    assertEquals(10000, requestConfig.getConnectTimeout().toMilliseconds());
    assertEquals(20000, requestConfig.getResponseTimeout().toMilliseconds());
    assertEquals(30000, requestConfig.getConnectionRequestTimeout().toMilliseconds());
  }

  private static Stream<Arguments> provideDeleteRequestBodies() {
    return Stream.of(
        Arguments.of(
            "one SCA device",
            "{\"entityId\":\"AH00000000000000000000001\","
                + "\"entityType\":\"accountHolder\","
                + "\"scaDeviceIds\":[\"BSDR00000000000000000000000001\"]}"),
        Arguments.of(
            "multiple SCA devices",
            "{\"entityId\":\"PI00000000000000000000001\","
                + "\"entityType\":\"paymentInstrument\","
                + "\"scaDeviceIds\":[\"BSDR00000000000000000000000001\","
                + "\"BSDR00000000000000000000000002\"]}"));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("provideDeleteRequestBodies")
  public void testDeleteRequestPreservesJsonBody(String description, String requestBody)
      throws Exception {
    HttpUriRequestBase request = createDeleteRequest(requestBody);

    assertInstanceOf(HttpDelete.class, request);
    assertEquals("DELETE", request.getMethod());
    assertNotNull(request.getEntity());
    assertEquals(
        requestBody,
        new String(request.getEntity().getContent().readAllBytes(), StandardCharsets.UTF_8));
  }

  @Test
  public void testDeleteRequestWithNullBodyDoesNotAttachEntity() throws Exception {
    assertNull(createDeleteRequest(null).getEntity());
  }

  @Test
  public void testDeleteRequestWithEmptyBodyDoesNotAttachEntity() throws Exception {
    assertNull(createDeleteRequest("").getEntity());
  }

  private HttpUriRequestBase createDeleteRequest(String requestBody) throws Exception {
    return new AdyenHttpClient()
        .createRequest(
            "https://balanceplatform-api-test.adyen.com/bcl/v2/scaAssociations",
            requestBody,
            new Config().apiKey("test-api-key"),
            true,
            null,
            ApiConstants.HttpMethod.DELETE,
            Map.of());
  }

  @Test
  public void testUserAgentWithApplicationName() throws Exception {

    AdyenHttpClient client = new AdyenHttpClient();
    HttpUriRequestBase requestWithAppName =
        client.createRequest(
            "https://chekout.adyen.com",
            "{}",
            new Config().applicationName("test-app"),
            true,
            null,
            ApiConstants.HttpMethod.POST,
            Map.of());

    Header userAgent = requestWithAppName.getFirstHeader("User-Agent");
    assertNotNull(userAgent);
    assertEquals("test-app " + Client.LIB_NAME + "/" + Client.LIB_VERSION, userAgent.getValue());
  }

  @Test
  public void testUserAgentWithoutApplicationName() throws Exception {

    AdyenHttpClient client = new AdyenHttpClient();
    HttpUriRequestBase requestWithoutAppName =
        client.createRequest(
            "https://chekout.adyen.com",
            "{}",
            new Config(),
            true,
            null,
            ApiConstants.HttpMethod.POST,
            Map.of());

    Header userAgent = requestWithoutAppName.getFirstHeader("User-Agent");
    assertNotNull(userAgent);
    assertEquals(Client.LIB_NAME + "/" + Client.LIB_VERSION, userAgent.getValue());
  }

  @Test
  public void testRequestWithHttpHeaders() throws Exception {
    AdyenHttpClient client = new AdyenHttpClient();
    HashMap<String, String> additionalHeaders = new HashMap<>();
    additionalHeaders.put("Content-Type", "application/vnd.adyen+json");
    additionalHeaders.put("X-Custom-Header", "custom-value");

    RequestOptions requestOptions =
        new RequestOptions()
            .idempotencyKey("test-idempotency-key")
            .wwwAuthenticateHeader("www-authenticate-header")
            .additionalServiceHeaders(additionalHeaders);

    HttpUriRequestBase request =
        client.createRequest(
            "https://checkout-test.adyen.com/v68/payments",
            "{}",
            new Config(),
            true,
            requestOptions,
            ApiConstants.HttpMethod.POST,
            Map.of());

    Header idempotencyKeyHeader = request.getFirstHeader("Idempotency-Key");
    assertNotNull(idempotencyKeyHeader);
    assertEquals("test-idempotency-key", idempotencyKeyHeader.getValue());

    Header customHeader = request.getFirstHeader("X-Custom-Header");
    assertNotNull(customHeader);
    assertEquals("custom-value", customHeader.getValue());

    Header[] contentTypeHeaders = request.getHeaders("Content-Type");
    assertEquals(1, contentTypeHeaders.length);
    assertEquals("application/vnd.adyen+json", contentTypeHeaders[0].getValue());

    Header wwwAuthenticate = request.getFirstHeader("WWW-Authenticate");
    assertNotNull(wwwAuthenticate);
    assertEquals("www-authenticate-header", wwwAuthenticate.getValue());
  }

  @Test
  public void testMultipartRequestContainsFormFieldsAndBoundary(@TempDir Path temporaryDirectory)
      throws Exception {
    Path file = temporaryDirectory.resolve("QRMJC25GDZRKDM92.pdf");
    byte[] fileContents = "PDF contents".getBytes(StandardCharsets.UTF_8);
    Files.write(file, fileContents);

    Map<String, Object> formParams = new LinkedHashMap<>();
    formParams.put("context", "paCbInvoice");
    formParams.put("file", file.toFile());
    formParams.put("merchantAccount", "YourMerchantAccount");

    HashMap<String, String> additionalHeaders = new HashMap<>();
    additionalHeaders.put("Content-Type", "application/json");
    additionalHeaders.put("X-Custom-Header", "custom-value");
    RequestOptions requestOptions =
        new RequestOptions().additionalServiceHeaders(additionalHeaders);

    AdyenHttpClient client = new AdyenHttpClient();
    HttpUriRequestBase request =
        client.createMultipartRequest(
            "https://document-collector-test.adyen.com/v1/crossBorderInvoices",
            formParams,
            new Config().apiKey("test-api-key"),
            true,
            requestOptions,
            ApiConstants.HttpMethod.POST,
            Map.of());

    Header[] contentTypeHeaders = request.getHeaders("Content-Type");
    assertEquals(1, contentTypeHeaders.length);
    assertTrue(
        contentTypeHeaders[0].getValue().startsWith("multipart/form-data; boundary="),
        contentTypeHeaders[0]::getValue);
    assertEquals("custom-value", request.getFirstHeader("X-Custom-Header").getValue());
    assertEquals("test-api-key", request.getFirstHeader("x-api-key").getValue());

    HttpEntity entity = request.getEntity();
    assertNotNull(entity);
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    entity.writeTo(output);
    String body = output.toString(StandardCharsets.UTF_8);
    assertTrue(body.contains("name=\"context\""));
    assertTrue(body.contains("paCbInvoice"));
    assertTrue(body.contains("name=\"file\""));
    assertTrue(body.contains("filename=\"QRMJC25GDZRKDM92.pdf\""));
    assertTrue(body.contains("name=\"merchantAccount\""));
    assertTrue(body.contains("YourMerchantAccount"));
    assertTrue(body.contains(new String(fileContents, StandardCharsets.UTF_8)));
  }

  @Test
  public void testDefaultMultipartMethodSupportsLegacyClients() throws Exception {
    ClientInterface legacyClient =
        new ClientInterface() {
          @Override
          public String request(String endpoint, String requestBody, Config config) {
            return "response";
          }

          @Override
          public String request(
              String endpoint, String requestBody, Config config, boolean isApiKeyRequired) {
            return "response";
          }

          @Override
          public String request(
              String endpoint,
              String requestBody,
              Config config,
              boolean isApiKeyRequired,
              RequestOptions requestOptions) {
            return "response";
          }

          @Override
          public String request(
              String endpoint,
              String requestBody,
              Config config,
              boolean isApiKeyRequired,
              RequestOptions requestOptions,
              ApiConstants.HttpMethod httpMethod) {
            return "response";
          }

          @Override
          public String request(
              String endpoint,
              String requestBody,
              Config config,
              boolean isApiKeyRequired,
              RequestOptions requestOptions,
              ApiConstants.HttpMethod httpMethod,
              Map<String, String> params) {
            return "response";
          }
        };

    assertEquals("response", legacyClient.request("", "", new Config()));
    assertThrows(
        UnsupportedOperationException.class,
        () ->
            legacyClient.requestMultipart(
                "", Map.of(), new Config(), false, null, ApiConstants.HttpMethod.POST, null));
  }

  @Test
  public void testGetHttpClientReturnsSameInstance() {
    Client client = new Client("apiKey", Environment.TEST);
    ClientInterface first = client.getHttpClient();
    ClientInterface second = client.getHttpClient();
    assertSame(first, second);
  }

  @Test
  public void testClientCloseIsIdempotent() throws Exception {
    Client client = new Client("apiKey", Environment.TEST);
    client.getHttpClient();
    client.close();
    client.close();
  }

  @Test
  public void testBasicAuthenticationEncodesCredentialsAsUtf8() throws Exception {
    AdyenHttpClient client = new AdyenHttpClient();
    Config config = new Config().username("ws@Company.Test").password("p\u00e4ssw\u00f6rd\u20ac");

    HttpUriRequestBase request =
        client.createRequest(
            "https://pal-test.adyen.com/pal/servlet/Payment/v68/authorise",
            "{}",
            config,
            false,
            null,
            ApiConstants.HttpMethod.POST,
            Map.of());

    Header authorization = request.getFirstHeader("Authorization");
    assertNotNull(authorization);
    // Base64 of the UTF-8 bytes of "ws@Company.Test:p\u00e4ssw\u00f6rd\u20ac" (RFC 7617)
    assertEquals("Basic d3NAQ29tcGFueS5UZXN0OnDDpHNzd8O2cmTigqw=", authorization.getValue());
  }
}
