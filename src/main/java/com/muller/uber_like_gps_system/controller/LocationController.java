package com.muller.uber_like_gps_system.controller;

import com.muller.uber_like_gps_system.dto.SendLocationDTO;
import com.muller.uber_like_gps_system.service.LocationProducerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/location")
@RequiredArgsConstructor
public class LocationController {

    private final LocationProducerService locationProducerService;

    @PostMapping("/ping")
    public ResponseEntity<String> sendDeviceLocation(@RequestBody SendLocationDTO dto) {
        locationProducerService.sendLocation(dto);
        return ResponseEntity.ok("Device location sent to Kafka");
    }

}
