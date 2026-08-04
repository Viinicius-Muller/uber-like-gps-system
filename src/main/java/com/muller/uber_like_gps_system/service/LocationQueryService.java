package com.muller.uber_like_gps_system.service;

import com.muller.uber_like_gps_system.model.DeviceLocation;
import com.muller.uber_like_gps_system.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Point;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LocationQueryService {

    private final DeviceRepository deviceRepository;

    public Page<DeviceLocation> getLocationsByDeviceId(String deviceId, Pageable pageable) {
        return deviceRepository.findByDeviceId(deviceId, pageable);
    }

    public List<DeviceLocation> findNearby(Point point, Distance radius, Duration within) {
        return deviceRepository.findNearbyLatestLocations(point, radius, within);
    }
}
