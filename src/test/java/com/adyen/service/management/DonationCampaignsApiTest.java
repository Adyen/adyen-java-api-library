package com.adyen.service.management;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.adyen.BaseTest;
import com.adyen.Client;
import com.adyen.constants.ApiConstants.HttpMethod;
import com.adyen.model.management.ListNonprofitsRequest;
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class DonationCampaignsApiTest extends BaseTest {

  private static final String NONPROFITS_URL =
      "https://management-test.adyen.com/v3/companies/COMPANY_ID/nonprofits";

  @ParameterizedTest
  @ValueSource(strings = {"unsdg_6,unsdg_2", "unsdg_6", ""})
  public void testNonprofitGoalsArePassedAsOneString(String goal) throws Exception {
    Client client = createMockClientFromResponse("{}");

    new DonationCampaignsApi(client)
        .listNonprofits(
            "COMPANY_ID", "clean water", 2, 25, goal, new ListNonprofitsRequest(), null);

    verify(client.getHttpClient())
        .request(
            NONPROFITS_URL,
            "{}",
            client.getConfig(),
            false,
            null,
            HttpMethod.POST,
            Map.of("searchTerm", "clean water", "pageNumber", "2", "pageSize", "25", "goal", goal));
    verifyNoMoreInteractions(client.getHttpClient());
  }

  @Test
  public void testNonprofitGoalsAreOmittedWhenUnset() throws Exception {
    Client client = createMockClientFromResponse("{}");

    new DonationCampaignsApi(client).listNonprofits("COMPANY_ID", new ListNonprofitsRequest());

    verify(client.getHttpClient())
        .request(
            NONPROFITS_URL,
            "{}",
            client.getConfig(),
            false,
            null,
            HttpMethod.POST,
            Collections.emptyMap());
    verifyNoMoreInteractions(client.getHttpClient());
  }
}
