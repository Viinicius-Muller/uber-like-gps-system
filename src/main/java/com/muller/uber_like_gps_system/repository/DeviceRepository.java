package com.muller.uber_like_gps_system.repository;

import com.muller.uber_like_gps_system.model.DeviceLocation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DeviceRepository extends MongoRepository<DeviceLocation, String>, DeviceRepositoryCustom {
    Page<DeviceLocation> findByDeviceId(String deviceId, Pageable pageable);
}
