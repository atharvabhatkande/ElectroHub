-- Existing readings and bills are never changed. If existing meters or bill numbers break a rule, this version stops for this
-- tenant and the data stays as it is. PROJECT_STATUS.md contains queries that find such rows beforehand.

-- money is an exact decimal number, DOUBLE PRECISION cannot store 0.1 exactly
ALTER TABLE meter_type
    ALTER COLUMN rate_per_unit TYPE NUMERIC(12, 4),
    ALTER COLUMN fixed_charge TYPE NUMERIC(12, 2);
-- without a fixed number of decimals, because rounding would change old bills. BillingService rounds new bills
ALTER TABLE bill
    ALTER COLUMN rate_per_unit TYPE NUMERIC,
    ALTER COLUMN fixed_charge TYPE NUMERIC,
    ALTER COLUMN amount TYPE NUMERIC,
    ALTER COLUMN tax TYPE NUMERIC,
    ALTER COLUMN total_amount TYPE NUMERIC,
    ADD COLUMN tax_percent NUMERIC(5, 2);

-- a meter type without photo rules needs no photos. A missing rate stays missing: such a type cannot be billed
UPDATE meter_type SET photos_required = 0 WHERE photos_required IS NULL;
UPDATE meter_type SET photos_interval = 0 WHERE photos_interval IS NULL;
ALTER TABLE meter_type
    ALTER COLUMN photos_required SET DEFAULT 0,
    ALTER COLUMN photos_required SET NOT NULL,
    ALTER COLUMN photos_interval SET DEFAULT 0,
    ALTER COLUMN photos_interval SET NOT NULL;

-- the number on the meter on the day of installation. Unknown (null) for older meters
ALTER TABLE customer_meter
    ADD COLUMN initial_reading BIGINT CHECK (initial_reading >= 0),
    ALTER COLUMN customer_id SET NOT NULL,
    ALTER COLUMN customer_meter_connection_id SET NOT NULL,
    ALTER COLUMN meter_no SET NOT NULL,
    ALTER COLUMN meter_status SET NOT NULL;

-- one reading per meter and calendar month, stored as the first day of the month.
-- Older readings get their month too, except where a meter already has several readings in one month
ALTER TABLE meter_reading ADD COLUMN billing_month DATE;
UPDATE meter_reading r
SET billing_month = date_trunc('month', r.reading_date)
WHERE r.customer_meter_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM meter_reading other
                  WHERE other.customer_meter_id = r.customer_meter_id
                    AND other.id <> r.id
                    AND date_trunc('month', other.reading_date) = date_trunc('month', r.reading_date));
ALTER TABLE meter_reading ADD CONSTRAINT uk_meter_reading_month UNIQUE (customer_meter_id, billing_month);

-- NOT VALID: PostgreSQL checks every new row, but accepts the rows that already exist
ALTER TABLE meter_reading
    ADD CONSTRAINT ck_meter_reading CHECK (
        customer_meter_id IS NOT NULL AND previous_reading IS NOT NULL AND current_reading IS NOT NULL
        AND previous_reading >= 0 AND current_reading >= previous_reading) NOT VALID;
ALTER TABLE bill
    ADD CONSTRAINT uk_bill_number UNIQUE (bill_number),
    ADD CONSTRAINT ck_bill CHECK (
        customer_meter_id IS NOT NULL AND meter_reading_id IS NOT NULL AND bill_number IS NOT NULL
        AND total_amount IS NOT NULL AND total_amount >= 0) NOT VALID;

-- photo_url holds the generated file name inside the photo folder
ALTER TABLE meter_reading_photo
    ALTER COLUMN meter_reading_id SET NOT NULL,
    ALTER COLUMN photo_url SET NOT NULL,
    ALTER COLUMN captured_at SET NOT NULL;
