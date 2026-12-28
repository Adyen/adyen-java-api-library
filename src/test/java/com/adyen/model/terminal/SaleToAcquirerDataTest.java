package com.adyen.model.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

public class SaleToAcquirerDataTest {

  private static final String NON_ASCII_STATEMENT = "Café Müller – Größe €";

  @Test
  public void toBase64EncodesJsonAsUtf8() {
    SaleToAcquirerData saleToAcquirerData = new SaleToAcquirerData();
    saleToAcquirerData.setShopperStatement(NON_ASCII_STATEMENT);

    String json =
        new String(
            Base64.getDecoder().decode(saleToAcquirerData.toBase64()), StandardCharsets.UTF_8);

    assertTrue(json.contains(NON_ASCII_STATEMENT));
  }

  @Test
  public void base64RoundTripPreservesNonAsciiValues() {
    SaleToAcquirerData saleToAcquirerData = new SaleToAcquirerData();
    saleToAcquirerData.setShopperStatement(NON_ASCII_STATEMENT);
    saleToAcquirerData.setStore("Zürich");

    SaleToAcquirerData parsed = SaleToAcquirerData.fromBase64(saleToAcquirerData.toBase64());

    assertEquals(NON_ASCII_STATEMENT, parsed.getShopperStatement());
    assertEquals("Zürich", parsed.getStore());
  }
}
