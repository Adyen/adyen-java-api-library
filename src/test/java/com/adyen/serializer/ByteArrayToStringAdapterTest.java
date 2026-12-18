/*
 *                       ######
 *                       ######
 * ############    ####( ######  #####. ######  ############   ############
 * #############  #####( ######  #####. ######  #############  #############
 *        ######  #####( ######  #####. ######  #####  ######  #####  ######
 * ###### ######  #####( ######  #####. ######  #####  #####   #####  ######
 * ###### ######  #####( ######  #####. ######  #####          #####  ######
 * #############  #############  #############  #############  #####  ######
 *  ############   ############  #############   ############  #####  ######
 *                                      ######
 *                               #############
 *                               ############
 *
 * Adyen Java API Library
 *
 * Copyright (c) 2019 Adyen B.V.
 * This file is open source and available under the MIT license.
 * See the LICENSE file for more info.
 */
package com.adyen.serializer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import org.apache.commons.codec.binary.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ByteArrayToStringAdapterTest {

  @Test
  public void testSerialize() {
    ByteArrayToStringAdapter adapter = new ByteArrayToStringAdapter();
    byte[] base64Bytes = Base64.encodeBase64("Bytes-To-Be-Encoded".getBytes());

    JsonElement serializedElement = adapter.serialize(base64Bytes, null, null);
    assertEquals("Qnl0ZXMtVG8tQmUtRW5jb2RlZA==", serializedElement.getAsString());
  }

  @Test
  public void testDeserialize() {
    ByteArrayToStringAdapter adapter = new ByteArrayToStringAdapter();
    byte[] base64Bytes = Base64.encodeBase64("Bytes-To-Be-Encoded".getBytes());

    JsonElement element = new JsonPrimitive("Qnl0ZXMtVG8tQmUtRW5jb2RlZA==");
    byte[] deserializedBytes = adapter.deserialize(element, null, null);

    assertArrayEquals(deserializedBytes, base64Bytes);
  }

  @Test
  public void testNonAsciiRoundTripUsesUtf8() {
    ByteArrayToStringAdapter adapter = new ByteArrayToStringAdapter();
    String text = "Gr\u00fc\u00dfe \u20ac";
    byte[] utf8Bytes = text.getBytes(StandardCharsets.UTF_8);

    assertEquals(text, adapter.serialize(utf8Bytes, null, null).getAsString());
    assertArrayEquals(utf8Bytes, adapter.deserialize(new JsonPrimitive(text), null, null));
  }
}
