package com.muller.uber_like_gps_system.service;

import com.mongodb.MongoException;
import com.muller.uber_like_gps_system.dto.SendLocationDTO;
import com.muller.uber_like_gps_system.model.DeviceLocation;
import jakarta.annotation.PreDestroy;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
public class LocationConsumerService {

    private static final Logger log = LoggerFactory.getLogger(LocationConsumerService.class);

    // if Mongo stays down, stop growing the retry buffer instead of filling the heap.
    private static final int MAX_BUFFERED_DEVICES = 50_000;

    private final MongoTemplate mongoTemplate;
    private final Validator validator;

    private final AtomicReference<ConcurrentHashMap<String, SendLocationDTO>> bufferRef =
            new AtomicReference<>(new ConcurrentHashMap<>());

    // Offsets consumed not yet written to Mongo. Acknowledged only after a successful flush.
    private final Deque<Acknowledgment> pendingAcks = new ConcurrentLinkedDeque<>();

    // Receives a Batch of Locations
    @KafkaListener(topics = "${kafka.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeLocationBatch(List<SendLocationDTO> locations, Acknowledgment ack) {
        log.info("Received batch of {} location pings from Kafka", locations.size());

        ConcurrentHashMap<String, SendLocationDTO> buffer = bufferRef.get();
        for (SendLocationDTO event : locations) {
            Set<ConstraintViolation<SendLocationDTO>> violations = validator.validate(event);
            if (!violations.isEmpty()) {
                log.warn("Discarding invalid location ping for device {}: {}", event.deviceId(), violations);
                continue;
            }

            buffer.merge(event.deviceId(), event, LocationConsumerService::newest);
        }

        // No acknowledgement, only after flush where we then commit
        pendingAcks.addLast(ack);
    }

    @Scheduled(fixedRate = 5000)
    public void flushBufferToMongo() {
        ConcurrentHashMap<String, SendLocationDTO> toFlush = bufferRef.getAndSet(new ConcurrentHashMap<>());
        List<Acknowledgment> acks = drainPendingAcks();

        if (toFlush.isEmpty()) {
            acks.forEach(Acknowledgment::acknowledge);
            return;
        }

        List<DeviceLocation> deviceLocations = toFlush.values().stream().map((dto) -> {
            DeviceLocation deviceLocation = new DeviceLocation();

            deviceLocation.setDeviceId(dto.deviceId());
            deviceLocation.setCoordinates(new GeoJsonPoint(dto.longitude(), dto.latitude()));
            deviceLocation.setTimestamp(dto.timestamp());

            return deviceLocation;
        }).toList();

        try {
            BulkOperations bulkOps = mongoTemplate.bulkOps(BulkOperations.BulkMode.UNORDERED, DeviceLocation.class);
            bulkOps.insert(deviceLocations);
            bulkOps.execute();

            // Commits after producing
            acks.forEach(Acknowledgment::acknowledge);
            log.info("Flushed {} device locations to MongoDB", deviceLocations.size());
        } catch (DataAccessException | MongoException ex) {
            // Logs error and requeue
            log.error("MongoDB write failed, requeuing {} device locations for the next flush",
                    deviceLocations.size(), ex);
            requeue(toFlush, acks);
        }
    }

    @PreDestroy
    public void flushOnShutdown() {
        flushBufferToMongo();
    }

    // tracks back a failed flush into buffer, for retrying it in next queue
    private void requeue(ConcurrentHashMap<String, SendLocationDTO> failed, List<Acknowledgment> acks) {
        ConcurrentHashMap<String, SendLocationDTO> buffer = bufferRef.get();
        int dropped = 0;

        for (SendLocationDTO dto : failed.values()) {
            // Only merge back if the device is tracked or buffer size is not full.
            if (buffer.containsKey(dto.deviceId()) || buffer.size() < MAX_BUFFERED_DEVICES) {
                buffer.merge(dto.deviceId(), dto, LocationConsumerService::newest);
            } else {
                dropped++;
            }
        }

        if (dropped > 0) {
            log.warn("Buffer full ({} devices), dropped {} pings from the failed flush",
                    MAX_BUFFERED_DEVICES, dropped);
        }

        // Push back in reverse order.
        for (int i = acks.size() - 1; i >= 0; i--) {
            pendingAcks.addFirst(acks.get(i));
        }
    }

    private List<Acknowledgment> drainPendingAcks() {
        List<Acknowledgment> drained = new ArrayList<>();
        Acknowledgment ack;
        while ((ack = pendingAcks.pollFirst()) != null) {
            drained.add(ack);
        }
        return drained;
    }

    private static SendLocationDTO newest(SendLocationDTO existing, SendLocationDTO incoming) {
        return incoming.timestamp().isAfter(existing.timestamp()) ? incoming : existing;
    }
}
