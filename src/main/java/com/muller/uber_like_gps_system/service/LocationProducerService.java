package com.muller.uber_like_gps_system.service;

import com.muller.uber_like_gps_system.dto.SendLocationDTO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LocationProducerService {

    private static final String TOPIC = "device-locations";
    private static final Logger log = LoggerFactory.getLogger(LocationProducerService.class);
    private final KafkaTemplate<String, SendLocationDTO> kafkaTemplate;

    public void sendLocation(SendLocationDTO dto) {
        log.info("Sending device location message to Kafka: "+dto.deviceId());
        kafkaTemplate.send(TOPIC, dto.deviceId(), dto);
    }
}
