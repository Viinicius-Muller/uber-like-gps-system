package com.muller.uber_like_gps_system.controller;

import com.muller.uber_like_gps_system.dto.SendLocationDTO;
import com.muller.uber_like_gps_system.model.DeviceLocation;
import com.muller.uber_like_gps_system.service.LocationProducerService;
import com.muller.uber_like_gps_system.service.LocationQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/location")
@RequiredArgsConstructor
public class LocationController {

    private final LocationProducerService locationProducerService;
    private final LocationQueryService locationQueryService;

    @PostMapping("/ping")
    public ResponseEntity<String> sendDeviceLocation(@RequestBody @Valid SendLocationDTO dto) {
        // Loads Timestamp from server
        SendLocationDTO serverStampedDto = new SendLocationDTO(dto);
        locationProducerService.sendLocation(serverStampedDto);
        return ResponseEntity.ok("Device location sent to Kafka");
    }

    @GetMapping("/device/{id}")
    public ResponseEntity<Page<DeviceLocation>> getLocationsByDeviceId(
            @PathVariable @NotBlank(message = "deviceId must not be blank") String id,

            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "page must be 0 or greater") int page,

            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be at least 1")
            @Max(value = 100, message = "size must not exceed 100") int size,

            @RequestParam(defaultValue = "timestamp")
            @Pattern(regexp = "timestamp|deviceId", message = "sortBy must be one of: timestamp, deviceId")
            String sortBy,

            @RequestParam(defaultValue = "DESC")
            @Pattern(regexp = "(?i)asc|desc", message = "direction must be ASC or DESC")
            String direction) {
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<DeviceLocation> deviceLocations = locationQueryService.getLocationsByDeviceId(id, pageable);
        return ResponseEntity.ok(deviceLocations);
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<DeviceLocation>> getNearbyDrivers(
            @RequestParam
            @DecimalMin(value = "-90", message = "lat limits are between 90 and -90")
            @DecimalMax(value = "90", message = "lat limits are between 90 and -90") double lat,

            @RequestParam
            @DecimalMin(value = "-180", message = "lon limits are between 180 and -180")
            @DecimalMax(value = "180", message = "lon limits are between 180 and -180") double lon,

            @RequestParam
            @DecimalMin(value = "0", inclusive = false, message = "radiusKm must be greater than 0")
            @DecimalMax(value = "1000", message = "radiusKm must not exceed 1000") double radiusKm,

            @RequestParam(defaultValue = "2")
            @Min(value = 1, message = "withinMinutes must be at least 1")
            @Max(value = 1440, message = "withinMinutes must not exceed 1440") long withinMinutes) {

        // Spring Data Point (Longitude, Latitude)
        Point searchPoint = new Point(lon, lat);
        Distance searchRadius = new Distance(radiusKm, Metrics.KILOMETERS);
        Duration within = Duration.ofMinutes(withinMinutes);

        List<DeviceLocation> nearbyLocations =
                locationQueryService.findNearby(searchPoint, searchRadius, within);

        return ResponseEntity.ok(nearbyLocations);
    }
}
