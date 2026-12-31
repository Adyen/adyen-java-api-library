package com.adyen.service.balanceplatform;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.adyen.BaseTest;
import com.adyen.Client;
import com.adyen.constants.ApiConstants.HttpMethod;
import com.adyen.model.RequestOptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class ScaDeviceManagementApiTest extends BaseTest {

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  public void testDeletesAnScaDeviceWithAnEmptyResponse(boolean withOptions) throws Exception {
    Client client = createMockClientFromResponse("");
    ScaDeviceManagementApi service = new ScaDeviceManagementApi(client);
    RequestOptions options =
        withOptions ? new RequestOptions().idempotencyKey("delete-sca-device") : null;

    if (withOptions) {
      service.deleteScaDevice("BSDR42XV3223223S5N6CDQDGH53M8H", options);
    } else {
      service.deleteScaDevice("BSDR42XV3223223S5N6CDQDGH53M8H");
    }

    verify(client.getHttpClient())
        .request(
            "https://balanceplatform-api-test.adyen.com/bcl/v2/scaDevices/BSDR42XV3223223S5N6CDQDGH53M8H",
            null,
            client.getConfig(),
            false,
            options,
            HttpMethod.DELETE,
            null);
  }

  @Test
  public void testRejectsAMissingDeviceIdBeforeMakingAnyRequest() {
    Client client = createMockClientFromResponse("");

    assertThrows(
        IllegalArgumentException.class,
        () -> new ScaDeviceManagementApi(client).deleteScaDevice(null));

    verifyNoInteractions(client.getHttpClient());
  }
}
