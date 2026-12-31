package com.adyen.service.management;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.adyen.BaseTest;
import com.adyen.Client;
import com.adyen.constants.ApiConstants.HttpMethod;
import com.adyen.model.RequestOptions;
import com.adyen.model.management.CertificateSearchResponse;
import com.adyen.model.management.ClientCertificateRequest;
import com.adyen.model.management.ClientCertificateWithChain;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

public class ClientCertificatesCompanyLevelApiTest extends BaseTest {

  private static final String URL =
      "https://management-test.adyen.com/v3/companies/COMPANY_ID/clientCertificates";

  @Test
  public void testGenerateClientCertificateSendsRequestAndOptions() throws Exception {
    Client client = createMockClientFromFile("mocks/management/client-certificate.json");
    RequestOptions options = new RequestOptions().idempotencyKey("generate-certificate");
    ClientCertificateRequest request =
        new ClientCertificateRequest()
            .apiCredential("S2-00000000000000000000000000")
            .certificateSigningRequest("test-csr");

    ClientCertificateWithChain response =
        new ClientCertificatesCompanyLevelApi(client)
            .generateClientCertificate("COMPANY_ID", request, options);

    verify(client.getHttpClient())
        .request(
            URL,
            "{\"apiCredential\":\"S2-00000000000000000000000000\","
                + "\"certificateSigningRequest\":\"test-csr\"}",
            client.getConfig(),
            false,
            options,
            HttpMethod.POST,
            null);
    verifyNoMoreInteractions(client.getHttpClient());
    assertEquals("CERT00000000000000000001", response.getId());
    assertEquals("1234567890", response.getSerialNumber());
    assertEquals("CN=test", response.getSubjectDN());
    assertArrayEquals("AQID".getBytes(StandardCharsets.UTF_8), response.getCaChain().get(0));
    assertArrayEquals("BwgJ".getBytes(StandardCharsets.UTF_8), response.getLeaf());
  }

  @Test
  public void testListClientCertificates() throws Exception {
    Client client = createMockClientFromFile("mocks/management/client-certificates.json");

    CertificateSearchResponse response =
        new ClientCertificatesCompanyLevelApi(client).listClientCertificates("COMPANY_ID");

    verify(client.getHttpClient())
        .request(URL, null, client.getConfig(), false, null, HttpMethod.GET, null);
    verifyNoMoreInteractions(client.getHttpClient());
    assertEquals(1, response.getData().size());
    assertEquals("CERT00000000000000000001", response.getData().get(0).getId());
    assertArrayEquals(
        "AQID".getBytes(StandardCharsets.UTF_8), response.getData().get(0).getCaChain().get(0));
  }

  @Test
  public void testMissingCompanyIdFailsBeforeSending() {
    Client client = createMockClientFromResponse("{}");
    ClientCertificatesCompanyLevelApi api = new ClientCertificatesCompanyLevelApi(client);

    assertThrows(IllegalArgumentException.class, () -> api.listClientCertificates(null));
    assertThrows(
        IllegalArgumentException.class,
        () -> api.generateClientCertificate(null, new ClientCertificateRequest()));
    verifyNoInteractions(client.getHttpClient());
  }
}
