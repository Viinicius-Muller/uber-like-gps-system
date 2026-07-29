package com.muller.uber_like_gps_system.model;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "device_locations")
@Getter
@Setter
public class DeviceLocation {

    @Id
    private String id;

    private String deviceId;

    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2D)
    private GeoJsonPoint coordinates; // stores coordinates in [lat, long]

    private LocalDateTime timestamp;
}
