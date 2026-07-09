-- Add advanced booking fields
ALTER TABLE parcels 
ADD COLUMN booking_reference VARCHAR(50),
ADD COLUMN volumetric_weight DECIMAL(10,2),
ADD COLUMN idempotency_key VARCHAR(100);

-- Make booking_reference and idempotency_key unique (ignoring deleted rows if possible, but postgres partial index is better)
CREATE UNIQUE INDEX uk_parcel_booking_ref ON parcels(booking_reference) WHERE is_deleted = FALSE;
CREATE UNIQUE INDEX uk_parcel_idempotency ON parcels(idempotency_key) WHERE is_deleted = FALSE;
