package com.muller.uber_like_gps_system.repository;

import com.muller.uber_like_gps_system.model.DeviceLocation;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Point;

import java.time.Duration;
import java.util.List;

public interface DeviceRepositoryCustom {
    List<DeviceLocation> findNearbyLatestLocations(Point point, Distance radius, Duration within);
}
