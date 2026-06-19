DROP TABLE meter_billing_plan;

ALTER TABLE meter_type
    ADD fixed_charge DOUBLE PRECISION;

ALTER TABLE meter_type
    ADD photos_interval INTEGER;

ALTER TABLE meter_type
    ADD photos_required INTEGER;

ALTER TABLE meter_type
    ADD rate_per_unit DOUBLE PRECISION;
