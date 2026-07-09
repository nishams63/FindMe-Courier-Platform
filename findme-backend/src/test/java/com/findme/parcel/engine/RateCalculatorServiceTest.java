package com.findme.parcel.engine;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateCalculatorServiceTest {

    private RateCalculatorService rateCalculatorService;

    @BeforeEach
    void setUp() {
        rateCalculatorService = new RateCalculatorService();
    }

    @Test
    void testVolumetricWeight_ValidDimensions() {
        // 50 x 40 x 30 = 60000 / 5000 = 12.00
        BigDecimal volWeight = rateCalculatorService.calculateVolumetricWeight("50x40x30");
        assertEquals(new BigDecimal("12.00"), volWeight);
    }

    @Test
    void testVolumetricWeight_InvalidDimensions() {
        BigDecimal volWeight = rateCalculatorService.calculateVolumetricWeight("50x40");
        assertEquals(BigDecimal.ZERO, volWeight);
    }

    @Test
    void testVolumetricWeight_NullDimensions() {
        BigDecimal volWeight = rateCalculatorService.calculateVolumetricWeight(null);
        assertEquals(BigDecimal.ZERO, volWeight);
    }

    @Test
    void testCourierCharge_ActualWeightHigher() {
        // Actual 15kg, Vol 12kg -> uses 15kg -> 15 * 50 = 750
        BigDecimal charge = rateCalculatorService.calculateCourierCharge(new BigDecimal("15.0"), new BigDecimal("12.0"));
        assertEquals(new BigDecimal("750.00"), charge);
    }

    @Test
    void testCourierCharge_VolumetricWeightHigher() {
        // Actual 5kg, Vol 12.5kg -> ceil to 13kg -> 13 * 50 = 650
        BigDecimal charge = rateCalculatorService.calculateCourierCharge(new BigDecimal("5.0"), new BigDecimal("12.5"));
        assertEquals(new BigDecimal("650.00"), charge);
    }

    @Test
    void testCourierCharge_Minimum1Kg() {
        // Actual 0.5kg -> ceil to 1kg -> 1 * 50 = 50
        BigDecimal charge = rateCalculatorService.calculateCourierCharge(new BigDecimal("0.5"), BigDecimal.ZERO);
        assertEquals(new BigDecimal("50.00"), charge);
    }

    @Test
    void testEstimateDeliveryDate_SameBranch() {
        UUID branchId = UUID.randomUUID();
        Instant now = Instant.now();
        Instant est = rateCalculatorService.estimateDeliveryDate(branchId, branchId, now);
        
        long diffHours = ChronoUnit.HOURS.between(now, est);
        assertTrue(diffHours >= 23 && diffHours <= 25); // 1 day
    }

    @Test
    void testEstimateDeliveryDate_DiffBranch() {
        UUID b1 = UUID.randomUUID();
        UUID b2 = UUID.randomUUID();
        Instant now = Instant.now();
        Instant est = rateCalculatorService.estimateDeliveryDate(b1, b2, now);
        
        long diffHours = ChronoUnit.HOURS.between(now, est);
        assertTrue(diffHours >= 71 && diffHours <= 73); // 3 days
    }
}
