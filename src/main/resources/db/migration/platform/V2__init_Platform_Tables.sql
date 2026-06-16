ALTER TABLE service_area
    DROP COLUMN biller_id;

ALTER TABLE service_area
    RENAME COLUMN technician_id to employee_id;

ALTER TABLE service_area
    ADD service_type VARCHAR(255);