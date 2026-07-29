package com.muller.uber_like_gps_system.model;

import com.muller.uber_like_gps_system.dto.SendLocationDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "device_locations")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DeviceLocation {

    @Id
    private String id;

    private String deviceId;

    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private GeoJsonPoint coordinates; // stores coordinates in [lat, long]

    private Instant timestamp;

    public DeviceLocation(SendLocationDTO dto) {
        this(
                null,
                dto.deviceId(),
                new GeoJsonPoint(dto.longitude(), dto.latitude()),
                Instant.now()
        );
    }
}
