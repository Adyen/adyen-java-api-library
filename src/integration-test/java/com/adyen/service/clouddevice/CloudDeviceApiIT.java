/*
 * Adyen Java API Library
 *
 * Copyright (c) 2026 Adyen B.V.
 * This file is open source and available under the MIT license.
 * See the LICENSE file for more info.
 */
package com.adyen.service.clouddevice;

import static com.adyen.IntegrationTestTags.EXTERNAL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.adyen.BaseIntegrationTest;
import com.adyen.model.clouddevice.CloudDeviceApiAsyncResponse;
import com.adyen.model.clouddevice.CloudDeviceApiRequest;
import com.adyen.model.clouddevice.CloudDeviceApiResponse;
import com.adyen.model.clouddevice.ConnectedDevicesResponse;
import com.adyen.model.clouddevice.DeviceStatus;
import com.adyen.model.clouddevice.DeviceStatusResponse;
import com.adyen.model.tapi.AmountsReq;
import com.adyen.model.tapi.ErrorCondition;
import com.adyen.model.tapi.EventNotification;
import com.adyen.model.tapi.EventToNotify;
import com.adyen.model.tapi.MessageCategory;
import com.adyen.model.tapi.MessageClass;
import com.adyen.model.tapi.MessageHeader;
import com.adyen.model.tapi.MessageType;
import com.adyen.model.tapi.POIData;
import com.adyen.model.tapi.PaymentRequest;
import com.adyen.model.tapi.PaymentResponse;
import com.adyen.model.tapi.PaymentTransaction;
import com.adyen.model.tapi.Response;
import com.adyen.model.tapi.Result;
import com.adyen.model.tapi.SaleData;
import com.adyen.model.tapi.SaleToPOIRequest;
import com.adyen.model.tapi.TransactionIDType;
import com.adyen.service.exception.ApiException;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

/**
 * Requires an online cloud terminal (cloudDeviceId) that completes test payments without a person.
 */
@Tag(EXTERNAL)
@Timeout(60)
@Execution(ExecutionMode.SAME_THREAD)
public class CloudDeviceApiIT extends BaseIntegrationTest {

  // payment retry settings
  private static final int BUSY_MAX_ATTEMPTS = 5;
  private static final long BUSY_RETRY_DELAY_MILLIS = 10_000;

  // ServiceID allows up to 10 alphanumeric characters; hyphens isolate the character-set rule.
  private static final String INVALID_SERVICE_ID = "inv-id-01";

  // Scenario: Send a synchronous payment to the cloud terminal
  @Test
  @Timeout(240)
  public void shouldCompleteSynchronousPaymentOnCloudDevice() throws ApiException, IOException {
    // Arrange
    CloudDeviceApi cloudDeviceApi = new CloudDeviceApi(getCloudDeviceClient());

    // Act
    SyncPaymentAttempt attempt = sendSynchronousPaymentWhenAvailable(cloudDeviceApi);
    CloudDeviceApiResponse response = attempt.response;

    // Assert
    assertNotNull(response, "The API response must not be null");
    assertNotNull(
        response.getSaleToPOIResponse(),
        () -> "The response must contain a SaleToPOIResponse but was: " + response);
    MessageHeader header = response.getSaleToPOIResponse().getMessageHeader();
    assertNotNull(header, "The response must contain a message header");
    assertEquals(getCloudDeviceId(), header.getPOIID(), "The response must come from the device");
    assertEquals(attempt.serviceId, header.getServiceID(), "The response must echo the service ID");
    PaymentResponse paymentResponse = response.getSaleToPOIResponse().getPaymentResponse();
    assertNotNull(paymentResponse, "The response must contain a payment response");
    Response paymentResult = paymentResponse.getResponse();
    assertNotNull(paymentResult, "The payment response must contain a Response object");
    assertEquals(
        Result.SUCCESS,
        paymentResult.getResult(),
        () ->
            "The payment must succeed but was: "
                + paymentResult.getErrorCondition()
                + " "
                + paymentResult.getAdditionalResponse());
    POIData poiData = paymentResponse.getPoiData();
    assertNotNull(poiData, "The payment response must contain POIData");
    TransactionIDType poiTransactionId = poiData.getPoITransactionID();
    assertNotNull(poiTransactionId, "The POIData must contain a POITransactionID");
    assertNotNull(
        poiTransactionId.getTransactionID(), "The POITransactionID must contain a transaction ID");
    assertFalse(
        poiTransactionId.getTransactionID().isBlank(), "The POI transaction ID must not be blank");
    SaleData saleData = paymentResponse.getSaleData();
    assertNotNull(saleData, "The payment response must contain SaleData");
    TransactionIDType saleTransactionId = saleData.getSaleTransactionID();
    assertNotNull(saleTransactionId, "The SaleData must contain a SaleTransactionID");
    assertEquals(
        attempt.saleTransactionId,
        saleTransactionId.getTransactionID(),
        "The response must echo the sale transaction ID");
  }

  // The terminal is shared with other test suites and answers Busy while it serves another
  // request. A Busy payment was never started, so retrying with a fresh request is safe.
  private SyncPaymentAttempt sendSynchronousPaymentWhenAvailable(CloudDeviceApi cloudDeviceApi)
      throws ApiException, IOException {
    SyncPaymentAttempt attempt = null;
    for (int attemptNumber = 1; attemptNumber <= BUSY_MAX_ATTEMPTS; attemptNumber++) {
      CloudDeviceApiRequest request = createPaymentRequest();
      String serviceId = request.getSaleToPOIRequest().getMessageHeader().getServiceID();
      String saleTransactionId =
          request
              .getSaleToPOIRequest()
              .getPaymentRequest()
              .getSaleData()
              .getSaleTransactionID()
              .getTransactionID();
      CloudDeviceApiResponse response =
          cloudDeviceApi.sync(getMerchantAccount(), getCloudDeviceId(), request);
      attempt = new SyncPaymentAttempt(serviceId, saleTransactionId, response);
      if (!isBusy(response) || attemptNumber == BUSY_MAX_ATTEMPTS) {
        break;
      }
      try {
        Thread.sleep(BUSY_RETRY_DELAY_MILLIS);
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();
        throw new IllegalStateException(
            "Interrupted while waiting for cloud terminal to become available", exception);
      }
    }
    return attempt;
  }

  private static boolean isBusy(CloudDeviceApiResponse response) {
    if (response == null
        || response.getSaleToPOIResponse() == null
        || response.getSaleToPOIResponse().getPaymentResponse() == null) {
      return false;
    }
    Response paymentResult = response.getSaleToPOIResponse().getPaymentResponse().getResponse();
    return paymentResult != null && paymentResult.getErrorCondition() == ErrorCondition.BUSY;
  }

  private static String newServiceId() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
  }

  // Scenario: List devices with a cloud connection
  @Test
  public void shouldListCloudDeviceAmongConnectedDevices() throws ApiException, IOException {
    // Arrange
    CloudDeviceApi cloudDeviceApi = new CloudDeviceApi(getCloudDeviceClient());
    String cloudDeviceId = getCloudDeviceId();

    // Act
    ConnectedDevicesResponse response = cloudDeviceApi.getConnectedDevices(getMerchantAccount());

    // Assert
    assertNotNull(response, "The API response must not be null");
    assertNotNull(response.getUniqueDeviceIds(), "The response must contain device IDs");
    assertTrue(
        response.getUniqueDeviceIds().contains(cloudDeviceId),
        "The configured cloud device must have an active cloud connection");
  }

  // Scenario: Get the status of the cloud terminal
  @Test
  public void shouldReportCloudDeviceAsOnline() throws ApiException, IOException {
    // Arrange
    CloudDeviceApi cloudDeviceApi = new CloudDeviceApi(getCloudDeviceClient());

    // Act
    DeviceStatusResponse response =
        cloudDeviceApi.getDeviceStatus(getMerchantAccount(), getCloudDeviceId());

    // Assert
    assertNotNull(response, "The API response must not be null");
    assertEquals(getCloudDeviceId(), response.getDeviceId(), "The device ID must match");
    assertEquals(DeviceStatus.ONLINE, response.getStatus(), "The device must be online");
  }

  // Scenario: Synchronous payment with an invalid ServiceID is rejected
  @Test
  public void shouldReturnRejectEventWhenSynchronousPaymentHasInvalidServiceId()
      throws ApiException, IOException {
    // Arrange
    CloudDeviceApiRequest request = createPaymentRequest();
    request.getSaleToPOIRequest().getMessageHeader().setServiceID(INVALID_SERVICE_ID);
    CloudDeviceApi cloudDeviceApi = new CloudDeviceApi(getCloudDeviceClient());

    // Act
    CloudDeviceApiResponse response =
        cloudDeviceApi.sync(getMerchantAccount(), getCloudDeviceId(), request);

    // Assert
    assertNotNull(response, "The API response must not be null");
    assertNull(response.getSaleToPOIResponse(), "A rejected request must not return a response");
    assertRejectEvent(response.getSaleToPOIRequest());
  }

  // Scenario: Asynchronous payment with an invalid ServiceID is rejected
  @Test
  public void shouldReturnRejectEventWhenAsynchronousPaymentHasInvalidServiceId()
      throws ApiException, IOException {
    // Arrange
    CloudDeviceApiRequest request = createPaymentRequest();
    request.getSaleToPOIRequest().getMessageHeader().setServiceID(INVALID_SERVICE_ID);
    CloudDeviceApi cloudDeviceApi = new CloudDeviceApi(getCloudDeviceClient());

    // Act
    CloudDeviceApiAsyncResponse response =
        cloudDeviceApi.async(getMerchantAccount(), getCloudDeviceId(), request);

    // Assert
    assertNotNull(response, "The API response must not be null");
    assertNull(response.getResult(), "A rejected request must not be acknowledged with ok");
    assertRejectEvent(response.getSaleToPOIRequest());
  }

  private void assertRejectEvent(SaleToPOIRequest saleToPOIRequest) {
    assertNotNull(saleToPOIRequest, "The response must contain an event notification");
    MessageHeader header = saleToPOIRequest.getMessageHeader();
    assertNotNull(header, "The event notification must contain a message header");
    assertEquals(getCloudDeviceId(), header.getPOIID(), "The event must reference the device");
    assertEquals(
        INVALID_SERVICE_ID, header.getServiceID(), "The event must echo the rejected service ID");
    EventNotification eventNotification = saleToPOIRequest.getEventNotification();
    assertNotNull(eventNotification, "The response must contain an event notification");
    String eventDetails = eventNotification.getEventDetails();
    assertEquals(
        EventToNotify.REJECT,
        eventNotification.getEventToNotify(),
        () -> "An invalid ServiceID must be rejected: " + eventDetails);
    assertNotNull(eventDetails, "The rejection must include event details");
    assertFalse(eventDetails.isBlank(), "The rejection event details must not be blank");
    assertTrue(
        eventDetails.contains("ServiceID"),
        () -> "Expected rejection for invalid ServiceID, but got: " + eventDetails);
    byte[] rejectedMessage = eventNotification.getRejectedMessage();
    assertNotNull(rejectedMessage, "The rejection must include the rejected message");
    assertTrue(rejectedMessage.length > 0, "The rejected message must not be empty");
  }

  private CloudDeviceApiRequest createPaymentRequest() {
    String id = UUID.randomUUID().toString().replace("-", "");

    MessageHeader messageHeader = new MessageHeader();
    messageHeader.setProtocolVersion("3.0");
    messageHeader.setMessageClass(MessageClass.SERVICE);
    messageHeader.setMessageCategory(MessageCategory.PAYMENT);
    messageHeader.setMessageType(MessageType.REQUEST);
    messageHeader.setSaleID("cloud-device-it");
    messageHeader.setServiceID(newServiceId());
    messageHeader.setPOIID(getCloudDeviceId());

    TransactionIDType transactionId = new TransactionIDType();
    transactionId.setTransactionID("cloud-device-it-" + id);
    // Linux OffsetDateTime.now() includes nanoseconds (9 fractional digits), which cloud terminals
    // can misparse and reject as outside the allowed timestamp window.
    transactionId.setTimeStamp(OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS));
    SaleData saleData = new SaleData();
    saleData.setSaleTransactionID(transactionId);

    AmountsReq amountsReq = new AmountsReq();
    amountsReq.setCurrency("EUR");
    amountsReq.setRequestedAmount(BigDecimal.TEN);
    PaymentTransaction paymentTransaction = new PaymentTransaction();
    paymentTransaction.setAmountsReq(amountsReq);

    PaymentRequest paymentRequest = new PaymentRequest();
    paymentRequest.setSaleData(saleData);
    paymentRequest.setPaymentTransaction(paymentTransaction);

    SaleToPOIRequest saleToPOIRequest = new SaleToPOIRequest();
    saleToPOIRequest.setMessageHeader(messageHeader);
    saleToPOIRequest.setPaymentRequest(paymentRequest);

    CloudDeviceApiRequest request = new CloudDeviceApiRequest();
    request.setSaleToPOIRequest(saleToPOIRequest);
    return request;
  }

  private static final class SyncPaymentAttempt {
    private final String serviceId;
    private final String saleTransactionId;
    private final CloudDeviceApiResponse response;

    private SyncPaymentAttempt(
        String serviceId, String saleTransactionId, CloudDeviceApiResponse response) {
      this.serviceId = serviceId;
      this.saleTransactionId = saleTransactionId;
      this.response = response;
    }
  }
}
