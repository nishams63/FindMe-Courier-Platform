package com.findme.parcel;

import com.findme.common.ApiResponse;
import com.findme.parcel.dto.ParcelDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Public tracking endpoints — no authentication required.
 * Allows customers to track parcels by tracking number or phone.
 */
@RestController
@RequestMapping("/v1/tracking")
@RequiredArgsConstructor
@Tag(name = "Public Tracking", description = "Public parcel tracking (no authentication)")
public class TrackingController {

    private final ParcelService parcelService;

    @GetMapping("/{query}")
    @Operation(summary = "Track parcel by tracking number or receiver phone")
    public ResponseEntity<ApiResponse<List<ParcelDto>>> track(@PathVariable String query) {
        List<ParcelDto> results = parcelService.publicTrack(query);
        if (results.isEmpty()) {
            return ResponseEntity.ok(ApiResponse.error("No parcels found for: " + query));
        }
        return ResponseEntity.ok(ApiResponse.success(results));
    }
}
