package com.findme.parcel.engine;

import com.findme.common.exception.BadRequestException;
import com.findme.parcel.dto.ParcelDto;
import com.findme.parcel.entity.PaymentType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class ParcelValidationEngine {

    public void validateBooking(ParcelDto req) {
        if (req.getWeight() == null || req.getWeight().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Parcel weight must be greater than zero.");
        }

        if (req.getDimensions() != null && !req.getDimensions().isBlank()) {
            String dim = req.getDimensions().toLowerCase().replace(" ", "");
            if (!dim.matches("^\\d+(\\.\\d+)?x\\d+(\\.\\d+)?x\\d+(\\.\\d+)?$")) {
                throw new BadRequestException("Dimensions must be in the format 'L x W x H' (e.g., '10x10x10').");
            }
        }

        PaymentType paymentType = req.getPaymentType();
        if (paymentType == PaymentType.COD || paymentType == PaymentType.TOPAY) {
            if (req.getCodAmount() == null || req.getCodAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("COD amount must be greater than zero for COD/TOPAY parcels.");
            }
        } else {
            // If PREPAID, optionally ensure COD amount is 0 to avoid confusion
            if (req.getCodAmount() != null && req.getCodAmount().compareTo(BigDecimal.ZERO) > 0) {
                throw new BadRequestException("COD amount should be zero for PREPAID parcels.");
            }
        }
    }
}
