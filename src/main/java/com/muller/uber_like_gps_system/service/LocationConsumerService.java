package com.muller.uber_like_gps_system.service;

import com.muller.uber_like_gps_system.dto.SendLocationDTO;
import com.muller.uber_like_gps_system.model.DeviceLocation;
import jakarta.annotation.PreDestroy;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
public class LocationConsumerService {

    private static final Logger log = LoggerFactory.getLogger(LocationConsumerService.class);

    private final MongoTemplate mongoTemplate;
    private final Validator validator;

    private final AtomicReference<ConcurrentHashMap<String, SendLocationDTO>> bufferRef =
            new AtomicReference<>(new ConcurrentHashMap<>());

    // Receives a Batch of Locations
    @KafkaListener(topics = "${kafka.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeLocationBatch(List<SendLocationDTO> locations) {
        log.info("Received batch of {} location pings from Kafka", locations.size());

        ConcurrentHashMap<String, SendLocationDTO> buffer = bufferRef.get();
        for (SendLocationDTO event : locations) {
            Set<ConstraintViolation<SendLocationDTO>> violations = validator.validate(event);
            if (!violations.isEmpty()) {
                log.warn("Discarding invalid location ping for device {}: {}", event.deviceId(), violations);
                continue;
            }

            buffer.merge(event.deviceId(), event,
                    (existing, incoming) -> incoming.timestamp().isAfter(existing.timestamp()) ? incoming : existing);
        }
    }

    @Scheduled(fixedRate = 5000)
    public void flushBufferToMongo() {
        ConcurrentHashMap<String, SendLocationDTO> toFlush = bufferRef.getAndSet(new ConcurrentHashMap<>());
        if (toFlush.isEmpty()) {
            return;
        }

        List<DeviceLocation> deviceLocations = toFlush.values().stream().map((dto) -> {
            DeviceLocation deviceLocation = new DeviceLocation();

            deviceLocation.setDeviceId(dto.deviceId());
            deviceLocation.setCoordinates(new GeoJsonPoint(dto.longitude(), dto.latitude()));
            deviceLocation.setTimestamp(dto.timestamp());

            return deviceLocation;
        }).toList();

        BulkOperations bulkOps = mongoTemplate.bulkOps(BulkOperations.BulkMode.UNORDERED, DeviceLocation.class);

        bulkOps.insert(deviceLocations);

        bulkOps.execute();
        log.info("Flushed {} device locations to MongoDB", toFlush.size());
    }

    @PreDestroy
    public void flushOnShutdown() {
        flushBufferToMongo();
    }
}
