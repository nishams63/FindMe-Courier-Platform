package com.findme.parcel.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "parcel_tracking")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ParcelTracking {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parcel_id", nullable = false)
    private Parcel parcel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ParcelStatus status;

    @Column(name = "location", length = 200)
    private String location;

    @Column(name = "remarks", length = 500)
    private String remarks;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @Column(name = "latitude", precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "device_type", length = 100)
    private String deviceType;

    @Column(name = "application_version", length = 50)
    private String applicationVersion;

    @Column(name = "scan_method", length = 50)
    private String scanMethod;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
