package com.muller.uber_like_gps_system.service;

import com.muller.uber_like_gps_system.dto.SendLocationDTO;
import com.muller.uber_like_gps_system.model.DeviceLocation;
import com.muller.uber_like_gps_system.repository.DeviceRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LocationConsumerService {

    private static final Logger log = LoggerFactory.getLogger(LocationConsumerService.class);
    private final DeviceRepository deviceRepository;

    @KafkaListener(topics = "device-locations", groupId = "gps-group")
    public void consumeLocation(@Valid SendLocationDTO dto) {
        DeviceLocation deviceLocation = new DeviceLocation(dto);
        log.info("Received location update from device {} at {}, on {}",
                deviceLocation.getDeviceId(), deviceLocation.getTimestamp(), deviceLocation.getCoordinates());

        deviceRepository.save(deviceLocation);
        log.info("Successfully saved location in MongoDB");
    }
}
