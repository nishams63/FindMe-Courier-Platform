package com.findme.parcel;

import com.findme.parcel.entity.ParcelTracking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface ParcelTrackingRepository extends JpaRepository<ParcelTracking, UUID> {
    List<ParcelTracking> findByParcelIdOrderByCreatedAtDesc(UUID parcelId);
    List<ParcelTracking> findByParcelIdOrderByCreatedAtAsc(UUID parcelId);
}
