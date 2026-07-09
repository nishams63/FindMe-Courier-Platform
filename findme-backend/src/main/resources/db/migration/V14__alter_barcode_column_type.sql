-- V14: Alter barcode column in parcels table from VARCHAR(100) to TEXT
ALTER TABLE parcels ALTER COLUMN barcode TYPE TEXT;
