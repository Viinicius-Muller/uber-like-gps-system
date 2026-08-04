package com.muller.uber_like_gps_system.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record SendLocationDTO(
        @NotBlank(message = "deviceId must not be blank")
        String deviceId,
        @NotNull(message = "latitude is required")
        @DecimalMin(value = "-90", message = "Latitude limits are between 90 and -90")
        @DecimalMax(value = "90", message = "Latitude limits are between 90 and -90")
        Double latitude,
        @NotNull(message = "longitude is required")
        @DecimalMin(value = "-180", message = "Longitude limits are between 180 and -180")
        @DecimalMax(value = "180", message = "Longitude limits are between 180 and -180")
        Double longitude,
        Instant timestamp
) {
        public SendLocationDTO {
                if (timestamp == null) {
                        timestamp = Instant.now();
                }
        }

        public SendLocationDTO(SendLocationDTO dto) {
                this(dto.deviceId,
                        dto.latitude,
                        dto.longitude,
                        Instant.now());
        }
}
