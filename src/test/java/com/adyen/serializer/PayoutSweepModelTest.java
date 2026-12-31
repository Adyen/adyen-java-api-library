package com.adyen.serializer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.adyen.BaseTest;
import com.adyen.model.balanceplatform.PayoutSweepExecution;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.OffsetDateTime;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

public class PayoutSweepModelTest extends BaseTest {

  @ParameterizedTest
  @CsvSource({"succeeded,SUCCEEDED", "failed,FAILED", "skipped,", "futureResult,"})
  public void testReadsSupportedResultsAndToleratesRemovedOrUnknownResults(
      String wireResult, String expectedResultName) throws Exception {
    String json =
        getFileContents("mocks/balancePlatform/PayoutSweepExecution.json")
            .replace("{{RESULT}}", wireResult);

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
