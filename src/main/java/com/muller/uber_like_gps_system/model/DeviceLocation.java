package com.muller.uber_like_gps_system.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Duration;
import java.time.Instant;

import static org.springframework.data.mongodb.core.index.IndexOptions.expireAfter;

@Document(collection = "device_locations")
@CompoundIndex(name = "device_time_idx", def = "{'deviceId': 1, 'timestamp': -1}")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DeviceLocation {

    @Id
    private String id;

    private String deviceId;

    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private GeoJsonPoint coordinates; // stores coordinates in [lng, lat]

    @Indexed(expireAfter = "7d")  // 7 days
    private Instant timestamp;
}
