package com.adyen.serializer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.adyen.model.balanceplatform.PayoutSweepExecution;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.OffsetDateTime;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

public class PayoutSweepModelTest {

  @ParameterizedTest
  @CsvSource({"succeeded,SUCCEEDED", "failed,FAILED", "skipped,", "futureResult,"})
  public void testReadsSupportedResultsAndToleratesRemovedOrUnknownResults(
      String wireResult, String expectedResultName) throws Exception {
    String json =
        "{\"id\":\"SWPE1\",\"result\":\""
            + wireResult
            + "\",\"triggeredAt\":\"2026-02-16T08:00:00+02:00\","
            + "\"resultDetails\":{\"reason\":\"Counterparty account blocked\","
            + "\"reasonCode\":\"counterpartyAccountBlocked\","
            + "\"sweepConfigurationDisabled\":true,\"transferId\":\"4VXLNP68FCFE5FQ1\"}}";

    PayoutSweepExecution execution = PayoutSweepExecution.fromJson(json);

    assertEquals("SWPE1", execution.getId());
    assertEquals(
        expectedResultName, execution.getResult() == null ? null : execution.getResult().name());
    assertEquals(OffsetDateTime.parse("2026-02-16T08:00:00+02:00"), execution.getTriggeredAt());
    assertEquals("counterpartyAccountBlocked", execution.getResultDetails().getReasonCode());
    ObjectMapper mapper = new ObjectMapper();
    ObjectNode expected = (ObjectNode) mapper.readTree(json);
    if (expectedResultName == null) {
      expected.remove("result");
    }
    assertEquals(expected, mapper.readTree(execution.toJson()));
  }
}
