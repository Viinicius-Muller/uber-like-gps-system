package com.muller.uber_like_gps_system.repository;

import com.muller.uber_like_gps_system.model.DeviceLocation;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Point;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class DeviceRepositoryImpl implements DeviceRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public List<DeviceLocation> findNearbyLatestLocations(Point point, Distance radius, Duration within) {
        Instant cutoff = Instant.now().minus(within);

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("coordinates").withinSphere(new Circle(point, radius))), // Most selective filter
                Aggregation.match(Criteria.where("timestamp").gte(cutoff)), // Timestamp range
                Aggregation.sort(Sort.Direction.DESC, "timestamp"), // Order by timestamp
                Aggregation.group("deviceId")
                        .first(Aggregation.ROOT).as("latest"), // Select the latest coord from a device
                Aggregation.replaceRoot("latest")
        );

        return mongoTemplate.aggregate(
                aggregation,
                DeviceLocation.class,
                DeviceLocation.class
        ).getMappedResults();
    }
}
