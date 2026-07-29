package com.muller.uber_like_gps_system.repository;

import com.muller.uber_like_gps_system.model.DeviceLocation;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Point;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DeviceRepository extends MongoRepository<DeviceLocation, String> {
    List<DeviceLocation> findByDeviceIdOrderByTimestampDesc(String deviceId);

    List<DeviceLocation> findByCoordinatesNear(Point point, Distance distance);
}
