package com.muller.uber_like_gps_system.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SendLocationDTOTest {

    private final ObjectMapper mapper = JsonMapper.builder().build();

    @Test
    void defaultsTimestampWhenKeyIsAbsent() {
        SendLocationDTO dto = mapper.readValue(
                "{\"deviceId\":\"d1\",\"latitude\":10,\"longitude\":20}", SendLocationDTO.class);

        assertNotNull(dto.timestamp());
    }

    @Test
    void defaultsTimestampWhenKeyIsExplicitlyNull() {
        SendLocationDTO dto = mapper.readValue(
                "{\"deviceId\":\"d1\",\"latitude\":10,\"longitude\":20,\"timestamp\":null}",
                SendLocationDTO.class);

        assertNotNull(dto.timestamp());
    }

    @Test
    void keepsClientTimestampOnDeserialization() {
        SendLocationDTO dto = mapper.readValue(
                "{\"deviceId\":\"d1\",\"latitude\":10,\"longitude\":20,"
                        + "\"timestamp\":\"2020-01-01T00:00:00Z\"}", SendLocationDTO.class);

        assertEquals(Instant.parse("2020-01-01T00:00:00Z"), dto.timestamp());
    }

    @Test
    void copyConstructorReplacesClientTimestampWithServerTime() {
        SendLocationDTO client = new SendLocationDTO("d1", 10.0, 20.0, Instant.parse("2020-01-01T00:00:00Z"));

        SendLocationDTO stamped = new SendLocationDTO(client);

        assertNotNull(stamped.timestamp());
        assertEquals(true, stamped.timestamp().isAfter(client.timestamp()));
    }

    @Test
    void defaultsTimestampWhenConstructedWithNull() {
        SendLocationDTO dto = new SendLocationDTO("d1", 10.0, 20.0, null);

        assertNotNull(dto.timestamp());
    }
}
