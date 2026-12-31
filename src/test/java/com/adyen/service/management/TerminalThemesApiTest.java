package com.adyen.service.management;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.adyen.BaseTest;
import com.adyen.Client;
import com.adyen.constants.ApiConstants.HttpMethod;
import com.adyen.model.RequestOptions;
import com.adyen.model.management.CreateThemeRequest;
import com.adyen.model.management.CreateThemeResponse;
import com.adyen.model.management.ListThemesResponse;
import com.adyen.model.management.ThemeAsset;
import com.adyen.model.management.ThemeMode;
import com.adyen.model.management.ThemeUpdateRequest;
import com.adyen.model.management.ThemeWithAssetDetails;
import com.adyen.model.management.UpdateThemeResponse;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

public class TerminalThemesApiTest extends BaseTest {

  private static final String BASE_URL = "https://management-test.adyen.com/v3";
  private static final String THEME_ID = "THEME0000000000000000001";

  private static String themesUrl(boolean company) {
    return BASE_URL
        + (company ? "/companies/COMPANY_ID" : "/merchants/MERCHANT_ID")
        + "/terminalThemes";
  }

  private static void verifyOnlyRequest(
      Client client, String url, String body, HttpMethod method, Map<String, String> query)
      throws Exception {
    verify(client.getHttpClient())
        .request(url, body, client.getConfig(), false, null, method, query);
    verifyNoMoreInteractions(client.getHttpClient());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  public void testCreateTheme(boolean company) throws Exception {
    Client client = createMockClientFromFile("mocks/management/terminal-theme.json");
    CreateThemeRequest request = new CreateThemeRequest().mode(ThemeMode.DARK).name("Store theme");

    CreateThemeResponse response =
        company
            ? new TerminalThemesCompanyLevelApi(client)
                .createTerminalThemeForCompany("COMPANY_ID", request)
            : new TerminalThemesMerchantLevelApi(client)
                .createTerminalThemeForMerchant("MERCHANT_ID", request);

    verifyOnlyRequest(
        client,
        themesUrl(company),
        "{\"mode\":\"dark\",\"name\":\"Store theme\"}",
        HttpMethod.POST,
        null);
    assertEquals(THEME_ID, response.getId());
    assertEquals(ThemeMode.DARK, response.getMode());
    assertEquals("Store theme", response.getName());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  public void testGetThemeWithAssets(boolean company) throws Exception {
    Client client = createMockClientFromFile("mocks/management/terminal-theme.json");

    ThemeWithAssetDetails response =
        company
            ? new TerminalThemesCompanyLevelApi(client)
                .getTerminalThemeByIdForCompany("COMPANY_ID", THEME_ID)
            : new TerminalThemesMerchantLevelApi(client)
                .getTerminalThemeByIdForMerchant("MERCHANT_ID", THEME_ID);

    verifyOnlyRequest(client, themesUrl(company) + "/" + THEME_ID, null, HttpMethod.GET, null);
    assertEquals(THEME_ID, response.getId());
    assertEquals(ThemeMode.DARK, response.getMode());
    assertEquals(1, response.getAssets().size());
    ThemeAsset asset = response.getAssets().get(0);
    assertEquals("S1F2", asset.getModel());
    assertEquals("logo", asset.getType());
    assertEquals("https://example.com/logo.png", asset.getUrl());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  public void testListThemesWithPaginationAndSearch(boolean company) throws Exception {
    Client client = createMockClientFromFile("mocks/management/terminal-themes.json");

    ListThemesResponse response =
        company
            ? new TerminalThemesCompanyLevelApi(client)
                .listTerminalThemesForCompany("COMPANY_ID", 20, 2, "Store theme", null)
            : new TerminalThemesMerchantLevelApi(client)
                .listTerminalThemesForMerchant("MERCHANT_ID", 20, 2, "Store theme", null);

    verifyOnlyRequest(
        client,
        themesUrl(company),
        null,
        HttpMethod.GET,
        Map.of("pageSize", "20", "page", "2", "search", "Store theme"));
    assertTrue(response.getHasNextPage());
    assertEquals(1, response.getData().size());
    assertEquals(THEME_ID, response.getData().get(0).getId());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  public void testListThemesOmitsUnsetQueryParameters(boolean company) throws Exception {
    Client client = createMockClientFromResponse("{\"data\":[],\"hasNextPage\":false}");

    ListThemesResponse response =
        company
            ? new TerminalThemesCompanyLevelApi(client).listTerminalThemesForCompany("COMPANY_ID")
            : new TerminalThemesMerchantLevelApi(client)
                .listTerminalThemesForMerchant("MERCHANT_ID");

    verifyOnlyRequest(client, themesUrl(company), null, HttpMethod.GET, Collections.emptyMap());
    assertFalse(response.getHasNextPage());
    assertTrue(response.getData().isEmpty());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  public void testUpdateTheme(boolean company) throws Exception {
    Client client = createMockClientFromFile("mocks/management/terminal-theme-updated.json");
    ThemeUpdateRequest request =
        new ThemeUpdateRequest().mode(ThemeUpdateRequest.ModeEnum.LIGHT).name("Updated theme");

    UpdateThemeResponse response =
        company
            ? new TerminalThemesCompanyLevelApi(client)
                .updateTerminalThemeForCompany("COMPANY_ID", THEME_ID, request)
            : new TerminalThemesMerchantLevelApi(client)
                .updateTerminalThemeForMerchant("MERCHANT_ID", THEME_ID, request);

    verifyOnlyRequest(
        client,
        themesUrl(company) + "/" + THEME_ID,
        "{\"mode\":\"light\",\"name\":\"Updated theme\"}",
        HttpMethod.PATCH,
        null);
    assertEquals(THEME_ID, response.getId());
    assertEquals(ThemeMode.LIGHT, response.getMode());
    assertEquals("Updated theme", response.getName());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  public void testDeleteThemeAcceptsEmptyResponse(boolean company) throws Exception {
    Client client = createMockClientFromResponse("");

    if (company) {
      new TerminalThemesCompanyLevelApi(client)
          .deleteTerminalThemeForCompany("COMPANY_ID", THEME_ID);
    } else {
      new TerminalThemesMerchantLevelApi(client)
          .deleteTerminalThemeForMerchant("MERCHANT_ID", THEME_ID);
    }

    verifyOnlyRequest(client, themesUrl(company) + "/" + THEME_ID, null, HttpMethod.DELETE, null);
  }

  @ParameterizedTest
  @CsvSource({"true,false", "true,true", "false,false", "false,true"})
  public void testUploadAndReplaceThemeAssetUseMultipart(
      boolean company, boolean replace, @TempDir Path temp) throws Exception {
    Client client = createMockClientFromFile("mocks/management/terminal-theme-asset.json");
    File file = Files.write(temp.resolve("logo.png"), new byte[] {1, 2, 3}).toFile();
    RequestOptions options = new RequestOptions().idempotencyKey("theme-asset");

    ThemeAsset response;
    if (company) {
      TerminalThemesCompanyLevelApi api = new TerminalThemesCompanyLevelApi(client);
      response =
          replace
              ? api.editTerminalThemeAssetForCompany(
                  "COMPANY_ID", THEME_ID, "logo", "S1F2", file, options)
              : api.addTerminalThemeAssetForCompany(
                  "COMPANY_ID", THEME_ID, "logo", "S1F2", file, options);
    } else {
      TerminalThemesMerchantLevelApi api = new TerminalThemesMerchantLevelApi(client);
      response =
          replace
              ? api.editTerminalThemeAssetForMerchant(
                  "MERCHANT_ID", THEME_ID, "logo", "S1F2", file, options)
              : api.addTerminalThemeAssetForMerchant(
                  "MERCHANT_ID", THEME_ID, "logo", "S1F2", file, options);
    }

    verify(client.getHttpClient())
        .requestMultipart(
            themesUrl(company) + "/" + THEME_ID + "/assets" + (replace ? "/replace" : ""),
            Map.of("file", file),
            client.getConfig(),
            false,
            options,
            HttpMethod.POST,
            Map.of("type", "logo", "model", "S1F2"));
    verifyNoMoreInteractions(client.getHttpClient());
    assertEquals("S1F2", response.getModel());
    assertEquals("logo", response.getType());
    assertEquals("https://example.com/logo.png", response.getUrl());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  public void testDeleteThemeAssetUsesQueryParameters(boolean company) throws Exception {
    Client client = createMockClientFromResponse("");

    if (company) {
      new TerminalThemesCompanyLevelApi(client)
          .deleteTerminalThemeAssetForCompany("COMPANY_ID", THEME_ID, "logo", "S1F2");
    } else {
      new TerminalThemesMerchantLevelApi(client)
          .deleteTerminalThemeAssetForMerchant("MERCHANT_ID", THEME_ID, "logo", "S1F2");
    }

    verifyOnlyRequest(
        client,
        themesUrl(company) + "/" + THEME_ID + "/assets",
        null,
        HttpMethod.DELETE,
        Map.of("type", "logo", "model", "S1F2"));
  }

  @ParameterizedTest
  @CsvSource({"company,companies", "merchant,merchants", "store,stores", "terminal,terminals"})
  public void testApplyAndUnapplyAtEveryLevel(String level, String segment) throws Exception {
    Client client = createMockClientFromResponse("");

    switch (level) {
      case "company":
        TerminalThemesCompanyLevelApi company = new TerminalThemesCompanyLevelApi(client);
        company.applyTerminalThemeForCompany("ACCOUNT_ID", THEME_ID);
        company.unapplyTerminalThemeForCompany("ACCOUNT_ID");
        break;
      case "merchant":
        TerminalThemesMerchantLevelApi merchant = new TerminalThemesMerchantLevelApi(client);
        merchant.applyTerminalThemeForMerchant("ACCOUNT_ID", THEME_ID);
        merchant.unapplyTerminalThemeForMerchant("ACCOUNT_ID");
        break;
      case "store":
        TerminalThemesStoreLevelApi store = new TerminalThemesStoreLevelApi(client);
        store.applyTerminalThemeForStore("ACCOUNT_ID", THEME_ID);
        store.unapplyTerminalThemeForStore("ACCOUNT_ID");
        break;
      case "terminal":
        TerminalThemesTerminalLevelApi terminal = new TerminalThemesTerminalLevelApi(client);
        terminal.applyTerminalThemeForTerminal("ACCOUNT_ID", THEME_ID);
        terminal.unapplyTerminalThemeForTerminal("ACCOUNT_ID");
        break;
      default:
        fail("Unexpected level: " + level);
    }

    String levelUrl = BASE_URL + "/" + segment + "/ACCOUNT_ID/terminalThemes";
    verify(client.getHttpClient())
        .request(
            levelUrl + "/" + THEME_ID + "/apply",
            null,
            client.getConfig(),
            false,
            null,
            HttpMethod.POST,
            null);
    verify(client.getHttpClient())
        .request(
            levelUrl + "/unapply", null, client.getConfig(), false, null, HttpMethod.POST, null);
    verifyNoMoreInteractions(client.getHttpClient());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  public void testAssetUploadsRejectMissingFileBeforeSending(boolean company) {
    Client client = createMockClientFromResponse("{}");

    if (company) {
      TerminalThemesCompanyLevelApi api = new TerminalThemesCompanyLevelApi(client);
      assertThrows(
          IllegalArgumentException.class,
          () -> api.addTerminalThemeAssetForCompany("COMPANY_ID", THEME_ID, "logo", "S1F2", null));
      assertThrows(
          IllegalArgumentException.class,
          () -> api.editTerminalThemeAssetForCompany("COMPANY_ID", THEME_ID, "logo", "S1F2", null));
    } else {
      TerminalThemesMerchantLevelApi api = new TerminalThemesMerchantLevelApi(client);
      assertThrows(
          IllegalArgumentException.class,
          () ->
              api.addTerminalThemeAssetForMerchant("MERCHANT_ID", THEME_ID, "logo", "S1F2", null));
      assertThrows(
          IllegalArgumentException.class,
          () ->
              api.editTerminalThemeAssetForMerchant("MERCHANT_ID", THEME_ID, "logo", "S1F2", null));
    }
    verifyNoInteractions(client.getHttpClient());
  }

  @Test
  public void testMissingPathParametersFailBeforeSending() {
    Client client = createMockClientFromResponse("{}");
    TerminalThemesCompanyLevelApi company = new TerminalThemesCompanyLevelApi(client);
    TerminalThemesMerchantLevelApi merchant = new TerminalThemesMerchantLevelApi(client);

    assertThrows(
        IllegalArgumentException.class,
        () -> company.getTerminalThemeByIdForCompany(null, THEME_ID));
    assertThrows(
        IllegalArgumentException.class,
        () -> company.getTerminalThemeByIdForCompany("COMPANY_ID", null));
    assertThrows(
        IllegalArgumentException.class,
        () -> merchant.getTerminalThemeByIdForMerchant(null, THEME_ID));
    assertThrows(
        IllegalArgumentException.class,
        () -> merchant.getTerminalThemeByIdForMerchant("MERCHANT_ID", null));
    assertThrows(
        IllegalArgumentException.class,
        () -> new TerminalThemesStoreLevelApi(client).applyTerminalThemeForStore(null, THEME_ID));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TerminalThemesTerminalLevelApi(client)
                .applyTerminalThemeForTerminal(null, THEME_ID));
    verifyNoInteractions(client.getHttpClient());
  }
}
