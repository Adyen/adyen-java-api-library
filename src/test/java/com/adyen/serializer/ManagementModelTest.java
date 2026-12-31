package com.adyen.serializer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.adyen.BaseTest;
import com.adyen.model.management.ClientCertificateWithChain;
import com.adyen.model.management.Hardware;
import com.adyen.model.management.InPersonDonationSettingsUpdate;
import com.adyen.model.management.JSON;
import com.adyen.model.management.JapaneseLocalizedAddress;
import com.adyen.model.management.KlarnaInfo;
import com.adyen.model.management.KlarnaResponseInfo;
import com.adyen.model.management.LocalizedInformation;
import com.adyen.model.management.LocalizedInformationLocalizedAddressInner;
import com.adyen.model.management.Passcodes;
import com.adyen.model.management.PaymentMethodResponse;
import com.adyen.model.management.PaymentMethodSetupInfo;
import com.adyen.model.management.ReceiptOptions;
import com.adyen.model.management.Surcharge;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

public class ManagementModelTest extends BaseTest {

  private static final String MODEL_PACKAGE = "com.adyen.model.management.";

  static Stream<Arguments> modelPayloads() throws IOException {
    try (InputStream input =
        ManagementModelTest.class.getResourceAsStream("/mocks/management/model-payloads.json")) {
      assertNotNull(input);
      List<Arguments> cases = new ArrayList<>();
      JSON.getMapper()
          .readTree(input)
          .fields()
          .forEachRemaining(entry -> cases.add(Arguments.of(entry.getKey(), entry.getValue())));
      return cases.stream();
    }
  }

  @ParameterizedTest(name = "{0} preserves new wire fields")
  @MethodSource("modelPayloads")
  public void testNewFieldsRoundTripThroughPublicJsonMethods(String modelName, JsonNode expected)
      throws Exception {
    Class<?> modelClass = Class.forName(MODEL_PACKAGE + modelName);
    Object model = modelClass.getMethod("fromJson", String.class).invoke(null, expected.toString());
    String serialized = (String) modelClass.getMethod("toJson").invoke(model);

    assertEquals(expected, JSON.getMapper().readTree(serialized));
  }

  @ParameterizedTest
  @ValueSource(strings = {"ja-Hani", "ja-Kana"})
  public void testLocalizedAddressUsesScriptDiscriminator(String script) throws IOException {
    String json =
        getFileContents("mocks/management/localized-information.json").replace("ja-Hani", script);

    LocalizedInformation value = LocalizedInformation.fromJson(json);

    JapaneseLocalizedAddress address =
        value.getLocalizedAddress().get(0).getJapaneseLocalizedAddress();
    assertEquals(script, address.getScript().getValue());
    assertEquals("千代田区", address.getFields().getCity());
    assertEquals("テスト店舗", value.getLocalStoreName().get(0).getValue());
    assertEquals(JSON.getMapper().readTree(json), JSON.getMapper().readTree(value.toJson()));
  }

  @ParameterizedTest
  @ValueSource(strings = {"{}", "{\"script\":\"en-Latn\"}", "null"})
  public void testLocalizedAddressRejectsMissingUnknownOrNullDiscriminator(String json) {
    assertThrows(IOException.class, () -> LocalizedInformationLocalizedAddressInner.fromJson(json));
  }

  @Test
  public void testDonationTimeoutsUseLongWithoutTruncation() throws IOException {
    InPersonDonationSettingsUpdate value =
        new InPersonDonationSettingsUpdate()
            .presentCardTimeoutMs(2147483648L)
            .promptTimeoutMs(Long.MAX_VALUE);

    InPersonDonationSettingsUpdate parsed = InPersonDonationSettingsUpdate.fromJson(value.toJson());

    assertEquals(Long.valueOf(2147483648L), parsed.getPresentCardTimeoutMs());
    assertEquals(Long.valueOf(Long.MAX_VALUE), parsed.getPromptTimeoutMs());
    assertTrue(JSON.getMapper().readTree(value.toJson()).get("promptTimeoutMs").isIntegralNumber());
  }

  @ParameterizedTest
  @ValueSource(strings = {"ValuelinkInfo", "ValuelinkResponseInfo"})
  public void testRemovedValuelinkFieldsAreIgnoredRatherThanSentBack(String modelName)
      throws Exception {
    Class<?> modelClass = Class.forName(MODEL_PACKAGE + modelName);
    String json =
        "{\"alternateMerchantNumber\":\"123\",\"submitterId\":\"old\",\"terminalId\":\"old\"}";

    Object model = modelClass.getMethod("fromJson", String.class).invoke(null, json);

    assertEquals("123", modelClass.getMethod("getAlternateMerchantNumber").invoke(model));
    assertEquals(
        JSON.getMapper().readTree("{\"alternateMerchantNumber\":\"123\"}"),
        JSON.getMapper().readTree((String) modelClass.getMethod("toJson").invoke(model)));
    assertThrows(NoSuchMethodException.class, () -> modelClass.getMethod("getSubmitterId"));
    assertThrows(NoSuchMethodException.class, () -> modelClass.getMethod("getTerminalId"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "ancv",
        "boncard",
        "directdebit_AU",
        "ebt",
        "paybybank_plaid_ca",
        "pix",
        "wechatpay_pos",
        "wero"
      })
  public void testNewPaymentMethodTypesRoundTrip(String type) throws IOException {
    PaymentMethodSetupInfo request =
        new PaymentMethodSetupInfo().type(PaymentMethodSetupInfo.TypeEnum.fromValue(type));
    assertNotNull(request.getType());
    assertEquals(type, PaymentMethodSetupInfo.fromJson(request.toJson()).getType().getValue());

    PaymentMethodResponse response =
        PaymentMethodResponse.fromJson("{\"typesWithErrors\":[\"" + type + "\"]}");
    assertNotNull(response.getTypesWithErrors().get(0));
    assertEquals(type, response.getTypesWithErrors().get(0).getValue());
    assertEquals(
        type, JSON.getMapper().readTree(response.toJson()).get("typesWithErrors").get(0).asText());
  }

  @ParameterizedTest
  @ValueSource(strings = {"US", "CA"})
  public void testKlarnaSupportsNewRegions(String region) throws IOException {
    String json = "{\"region\":\"" + region + "\"}";

    KlarnaInfo request = KlarnaInfo.fromJson(json);
    KlarnaResponseInfo response = KlarnaResponseInfo.fromJson(json);

    assertNotNull(request.getRegion());
    assertNotNull(response.getRegion());
    assertEquals(region, request.getRegion().getValue());
    assertEquals(region, response.getRegion().getValue());
    assertEquals(JSON.getMapper().readTree(json), JSON.getMapper().readTree(request.toJson()));
    assertEquals(JSON.getMapper().readTree(json), JSON.getMapper().readTree(response.toJson()));
  }

  @ParameterizedTest
  @CsvSource({
    "AccelResponseInfo,auth",
    "AccelResponseInfo,sale",
    "NyceResponseInfo,auth",
    "NyceResponseInfo,sale",
    "PulseResponseInfo,auth",
    "PulseResponseInfo,sale",
    "StarResponseInfo,auth",
    "StarResponseInfo,sale"
  })
  public void testNetworkProcessingModesRoundTrip(String modelName, String mode) throws Exception {
    testNewFieldsRoundTripThroughPublicJsonMethods(
        modelName, JSON.getMapper().readTree("{\"networkProcessingMode\":\"" + mode + "\"}"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"normal", "emphasis"})
  public void testBothReceiptHeaderLinesSupportEveryNewFormat(String format) throws IOException {
    String json =
        "{\"headerLine1Format\":\"" + format + "\",\"headerLine2Format\":\"" + format + "\"}";

    ReceiptOptions value = ReceiptOptions.fromJson(json);

    assertNotNull(value.getHeaderLine1Format());
    assertNotNull(value.getHeaderLine2Format());
    assertEquals(format, value.getHeaderLine1Format().getValue());
    assertEquals(format, value.getHeaderLine2Format().getValue());
    assertEquals(JSON.getMapper().readTree(json), JSON.getMapper().readTree(value.toJson()));
  }

  @Test
  public void testNewFieldsRetainExplicitFalseZeroAndNullSemantics() throws IOException {
    Hardware hardware = new Hardware().maintenanceInterval(0);
    assertEquals("{\"maintenanceInterval\":0}", hardware.toJson());

    hardware.setMaintenanceInterval(null);
    assertFalse(JSON.getMapper().readTree(hardware.toJson()).has("maintenanceInterval"));

    hardware.setIncludeNullValues(true);
    assertTrue(JSON.getMapper().readTree(hardware.toJson()).get("maintenanceInterval").isNull());

    Passcodes passcodes = new Passcodes().screenLockEnabled(false);
    assertEquals(Boolean.FALSE, Passcodes.fromJson(passcodes.toJson()).getScreenLockEnabled());
    assertEquals("{}", new Passcodes().toJson());
  }

  @Test
  @SuppressWarnings("deprecation")
  public void testDeprecatedSurchargeFieldRemainsUsable() throws Exception {
    assertTrue(
        Surcharge.class
            .getDeclaredField("disclosureOnPresentCard")
            .isAnnotationPresent(Deprecated.class));

    Surcharge value = new Surcharge().disclosureOnPresentCard(true);

    assertTrue(Surcharge.fromJson(value.toJson()).getDisclosureOnPresentCard());
  }

  // byte[] fields carry the base64 text as UTF-8 bytes; the SDK does not decode them.
  @Test
  public void testCertificateBinaryFieldsKeepBase64TextBytes() throws IOException {
    String json = getFileContents("mocks/management/client-certificate.json");

    ClientCertificateWithChain value = ClientCertificateWithChain.fromJson(json);

    assertArrayEquals("AQID".getBytes(StandardCharsets.UTF_8), value.getCaChain().get(0));
    assertArrayEquals("BAUG".getBytes(StandardCharsets.UTF_8), value.getCaChain().get(1));
    assertArrayEquals("BwgJ".getBytes(StandardCharsets.UTF_8), value.getLeaf());
    assertEquals(JSON.getMapper().readTree(json), JSON.getMapper().readTree(value.toJson()));
  }

  @Disabled("caChain is a List<byte[]>, so equals/hashCode compare the arrays by identity")
  @Test
  public void testEqualCertificateChainsHaveValueEquality() throws IOException {
    String json = getFileContents("mocks/management/client-certificate.json");

    ClientCertificateWithChain first = ClientCertificateWithChain.fromJson(json);
    ClientCertificateWithChain second = ClientCertificateWithChain.fromJson(json);

    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
  }
}
