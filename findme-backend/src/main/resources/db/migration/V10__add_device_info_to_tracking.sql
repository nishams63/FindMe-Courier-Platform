ALTER TABLE parcel_tracking
ADD COLUMN device_type VARCHAR(100),
ADD COLUMN application_version VARCHAR(50),
ADD COLUMN scan_method VARCHAR(50);
