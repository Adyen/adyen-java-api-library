package com.adyen.service.balanceplatform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.adyen.BaseTest;
import com.adyen.Client;
import com.adyen.constants.ApiConstants.HttpMethod;
import com.adyen.model.balanceplatform.TransactionRule;
import com.adyen.model.balanceplatform.TransactionRuleInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

public class TransactionRuleApiTest extends BaseTest {

  @ParameterizedTest
  @CsvSource({
    "BYPASS,bypass",
    "LIMITUSAGE,limitUsage",
    "ALLOWLIST,allowList",
    "BLOCKLIST,blockList",
    "MAXUSAGE,maxUsage",
    "VELOCITY,velocity"
  })
  public void testSendsOverridesWithNewAndExistingRuleTypes(
      TransactionRuleInfo.TypeEnum type, String wireType) throws Exception {
    String responseJson =
        "{\"id\":\"TR_NEW\",\"overridesRule\":\"TR_BASE\",\"type\":\"" + wireType + "\"}";
    Client client = createMockClientFromResponse(responseJson);
    TransactionRuleInfo request = new TransactionRuleInfo().overridesRule("TR_BASE").type(type);

    TransactionRule response = new TransactionRulesApi(client).createTransactionRule(request);

    ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
    verify(client.getHttpClient())
        .request(
            eq("https://balanceplatform-api-test.adyen.com/bcl/v2/transactionRules"),
            body.capture(),
            eq(client.getConfig()),
            eq(false),
            eq(null),
            eq(HttpMethod.POST),
            eq(null));
    ObjectMapper mapper = new ObjectMapper();
    assertEquals(
        mapper.readTree("{\"overridesRule\":\"TR_BASE\",\"type\":\"" + wireType + "\"}"),
        mapper.readTree(body.getValue()));
    assertEquals("TR_NEW", response.getId());
    assertEquals("TR_BASE", response.getOverridesRule());
    assertEquals(wireType, response.getType().getValue());
    assertEquals(mapper.readTree(responseJson), mapper.readTree(response.toJson()));
  }
}
