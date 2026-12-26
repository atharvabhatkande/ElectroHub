-- Where the biller was when entering the reading. Empty for older readings and when the browser gives no location.
ALTER TABLE meter_reading ADD COLUMN latitude DOUBLE PRECISION;
ALTER TABLE meter_reading ADD COLUMN longitude DOUBLE PRECISION;

ALTER TABLE meter_reading ADD CONSTRAINT ck_meter_reading_location CHECK (
    (latitude IS NULL AND longitude IS NULL)
    OR (latitude IS NOT NULL AND longitude IS NOT NULL AND latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180));
