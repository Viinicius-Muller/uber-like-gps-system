package com.muller.uber_like_gps_system.dto;

public record SendLocationDTO(
        String deviceId,
        double latitude,
        double longitude
) {
}
