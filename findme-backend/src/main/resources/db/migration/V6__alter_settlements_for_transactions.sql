-- V6: Alter settlements table to support incremental COD transaction chain
ALTER TABLE settlements ADD COLUMN parcel_id UUID REFERENCES parcels(id);
ALTER TABLE settlements ADD COLUMN settlement_type VARCHAR(30) NOT NULL DEFAULT 'COD_COLLECTION';

CREATE INDEX idx_settlement_parcel ON settlements(parcel_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_settlement_type ON settlements(settlement_type) WHERE is_deleted = FALSE;
