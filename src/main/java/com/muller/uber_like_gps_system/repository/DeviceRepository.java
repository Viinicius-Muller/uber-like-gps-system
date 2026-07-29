package com.muller.uber_like_gps_system.repository;

import com.muller.uber_like_gps_system.model.DeviceLocation;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DeviceRepository extends MongoRepository<DeviceLocation, String> {
}
