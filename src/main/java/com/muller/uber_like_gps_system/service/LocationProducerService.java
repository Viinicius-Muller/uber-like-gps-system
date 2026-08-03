package com.muller.uber_like_gps_system.service;

import com.muller.uber_like_gps_system.dto.SendLocationDTO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class LocationProducerService {

    private static final Logger log = LoggerFactory.getLogger(LocationProducerService.class);
    private final String topic;
    private final KafkaTemplate<String, SendLocationDTO> kafkaTemplate;

    public LocationProducerService(@Value("${kafka.topic}") String topic, KafkaTemplate<String, SendLocationDTO> kafkaTemplate) {
        this.topic = topic;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendLocation(SendLocationDTO dto) {
        log.info("Sending device location message to Kafka: "+dto.deviceId());
        kafkaTemplate.send(topic, dto.deviceId(), dto)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send location for device {}", dto.deviceId(), ex);
                    }
                });
    }
}
