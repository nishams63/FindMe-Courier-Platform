package com.findme.parcel.engine;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
public class RateCalculatorService {

    private static final BigDecimal VOLUMETRIC_DIVISOR = new BigDecimal("5000");
    private static final BigDecimal BASE_RATE_PER_KG = new BigDecimal("50.00");
    
    /**
     * Parse dimensions string (L x W x H in cm) and calculate volumetric weight.
     * Formula: (L * W * H) / 5000
     */
    public BigDecimal calculateVolumetricWeight(String dimensions) {
        if (dimensions == null || dimensions.isBlank()) {
            return BigDecimal.ZERO;
        }

        try {
            String[] parts = dimensions.toLowerCase().replace(" ", "").split("x");
            if (parts.length == 3) {
                BigDecimal l = new BigDecimal(parts[0]);
                BigDecimal w = new BigDecimal(parts[1]);
                BigDecimal h = new BigDecimal(parts[2]);
                
                return l.multiply(w).multiply(h).divide(VOLUMETRIC_DIVISOR, 2, RoundingMode.HALF_UP);
            }
        } catch (Exception e) {
            log.warn("Failed to parse dimensions for volumetric weight: {}", dimensions);
        }
        return BigDecimal.ZERO;
    }

    /**
     * Calculate courier charge based on chargeable weight (max of actual or volumetric).
     */
    public BigDecimal calculateCourierCharge(BigDecimal actualWeight, BigDecimal volumetricWeight) {
        BigDecimal chargeableWeight = actualWeight;
        if (volumetricWeight != null && volumetricWeight.compareTo(actualWeight) > 0) {
            chargeableWeight = volumetricWeight;
        }

        if (chargeableWeight == null || chargeableWeight.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        // Simple static pricing: 50 per KG, min 1 KG.
        BigDecimal kg = chargeableWeight.setScale(0, RoundingMode.UP); // ceil to next KG
        if (kg.compareTo(BigDecimal.ONE) < 0) {
            kg = BigDecimal.ONE;
        }

        return kg.multiply(BASE_RATE_PER_KG);
    }

    /**
     * Estimate delivery time.
     * Simple logic: same branch = 1 day, different branch = 3 days.
     */
    public Instant estimateDeliveryDate(UUID originBranchId, UUID destBranchId, Instant bookedAt) {
        int days = originBranchId.equals(destBranchId) ? 1 : 3;
        return bookedAt.plus(days, ChronoUnit.DAYS);
    }
}
