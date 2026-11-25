package com.adyen.serializer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

public class ByteArraySerializerTest {

  private static final String NON_ASCII = "Gr\u00fc\u00dfe \u20ac";

  private final ObjectMapper mapper =
      new ObjectMapper()
          .registerModule(
              new SimpleModule()
                  .addSerializer(byte[].class, new ByteArraySerializer())
                  .addDeserializer(byte[].class, new ByteArrayDeserializer()));

  @Test
  public void testSerializeDecodesBytesAsUtf8() throws Exception {
    String json = mapper.writeValueAsString(NON_ASCII.getBytes(StandardCharsets.UTF_8));

    assertEquals("\"" + NON_ASCII + "\"", json);
  }

  @Test
  public void testRoundTripPreservesNonAsciiBytes() throws Exception {
    byte[] original = NON_ASCII.getBytes(StandardCharsets.UTF_8);

    byte[] roundTripped = mapper.readValue(mapper.writeValueAsString(original), byte[].class);

    assertArrayEquals(original, roundTripped);
  }
}
