package com.findme.parcel.engine;

import com.findme.common.exception.BadRequestException;
import com.findme.parcel.dto.ParcelDto;
import com.findme.parcel.entity.PaymentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParcelValidationEngineTest {

    private ParcelValidationEngine validationEngine;

    @BeforeEach
    void setUp() {
        validationEngine = new ParcelValidationEngine();
    }

    @Test
    void testValidPrepaidBooking() {
        ParcelDto req = new ParcelDto();
        req.setWeight(new BigDecimal("2.5"));
        req.setPaymentType(PaymentType.PREPAID);
        req.setCodAmount(BigDecimal.ZERO);
        
        assertDoesNotThrow(() -> validationEngine.validateBooking(req));
    }

    @Test
    void testInvalidWeight() {
        ParcelDto req = new ParcelDto();
        req.setWeight(BigDecimal.ZERO);
        
        assertThrows(BadRequestException.class, () -> validationEngine.validateBooking(req));
    }

    @Test
    void testValidDimensions() {
        ParcelDto req = new ParcelDto();
        req.setWeight(new BigDecimal("1.0"));
        req.setPaymentType(PaymentType.PREPAID);
        req.setDimensions("10x20.5x30");
        
        assertDoesNotThrow(() -> validationEngine.validateBooking(req));
    }

    @Test
    void testInvalidDimensions() {
        ParcelDto req = new ParcelDto();
        req.setWeight(new BigDecimal("1.0"));
        req.setPaymentType(PaymentType.PREPAID);
        req.setDimensions("10x20"); // missing height
        
        assertThrows(BadRequestException.class, () -> validationEngine.validateBooking(req));
    }

    @Test
    void testValidCodBooking() {
        ParcelDto req = new ParcelDto();
        req.setWeight(new BigDecimal("1.0"));
        req.setPaymentType(PaymentType.COD);
        req.setCodAmount(new BigDecimal("500"));
        
        assertDoesNotThrow(() -> validationEngine.validateBooking(req));
    }

    @Test
    void testInvalidCodBooking_ZeroAmount() {
        ParcelDto req = new ParcelDto();
        req.setWeight(new BigDecimal("1.0"));
        req.setPaymentType(PaymentType.COD);
        req.setCodAmount(BigDecimal.ZERO);
        
        assertThrows(BadRequestException.class, () -> validationEngine.validateBooking(req));
    }

    @Test
    void testInvalidPrepaidBooking_WithCodAmount() {
        ParcelDto req = new ParcelDto();
        req.setWeight(new BigDecimal("1.0"));
        req.setPaymentType(PaymentType.PREPAID);
        req.setCodAmount(new BigDecimal("500"));
        
        assertThrows(BadRequestException.class, () -> validationEngine.validateBooking(req));
    }
}
