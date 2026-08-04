package com.muller.uber_like_gps_system.controller;

import com.muller.uber_like_gps_system.dto.SendLocationDTO;
import com.muller.uber_like_gps_system.model.DeviceLocation;
import com.muller.uber_like_gps_system.repository.DeviceRepository;
import com.muller.uber_like_gps_system.service.LocationProducerService;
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
import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/location")
@RequiredArgsConstructor
public class LocationController {

    private final LocationProducerService locationProducerService;
    private final DeviceRepository deviceRepository;

    @PostMapping("/ping")
    public ResponseEntity<String> sendDeviceLocation(@RequestBody @Valid SendLocationDTO dto) {
        // Loads Timestamp from server
        SendLocationDTO serverStampedDto = new SendLocationDTO(dto);
        locationProducerService.sendLocation(serverStampedDto);
        return ResponseEntity.ok("Device location sent to Kafka");
    }

    @GetMapping("/device/{id}")
    public ResponseEntity<Page<DeviceLocation>> getLocationsByDeviceId(@PathVariable String id,
                                                                       @RequestParam(defaultValue = "0") int page,
                                                                       @RequestParam(defaultValue = "10") int size,
                                                                       @RequestParam(defaultValue = "timestamp") String sortBy,
                                                                       @RequestParam(defaultValue = "DESC") String direction) {
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<DeviceLocation> deviceLocations = deviceRepository.findByDeviceId(id, pageable);
        return ResponseEntity.ok(deviceLocations);
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<DeviceLocation>> getNearbyDrivers(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam double radiusKm,
            @RequestParam(defaultValue = "2") long withinMinutes) {

        // Spring Data Point requires (Longitude, Latitude)
        Point searchPoint = new Point(lon, lat);
        Distance searchRadius = new Distance(radiusKm, Metrics.KILOMETERS);
        Duration within = Duration.ofMinutes(withinMinutes);

        List<DeviceLocation> nearbyLocations =
                deviceRepository.findNearbyLatestLocations(searchPoint, searchRadius, within);

        return ResponseEntity.ok(nearbyLocations);
    }
}
