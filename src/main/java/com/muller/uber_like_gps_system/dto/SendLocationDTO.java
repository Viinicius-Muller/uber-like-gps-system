package com.muller.uber_like_gps_system.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public record SendLocationDTO(
        @NotBlank(message = "deviceId must not be blank")
        String deviceId,
        @DecimalMin(value = "-90", message = "Latitude limit's are between 90 and -90")
        @DecimalMax(value = "90", message = "Latitude limit's are between 90 and -90")
        double latitude,
        @DecimalMin(value = "-180", message = "Longitute limit's are between 180 and -180")
        @DecimalMax(value = "180", message = "Longitute limit's are between 180 and -180")
        double longitude,
        Instant timestamp
) {
        public SendLocationDTO(SendLocationDTO dto) {
                this(dto.deviceId,
                        dto.latitude,
                        dto.longitude,
                        Instant.now());
        }
}
