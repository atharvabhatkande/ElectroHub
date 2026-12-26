-- This version changes no data. If existing rows break a rule, it stops and the application does not start.
-- PROJECT_STATUS.md contains queries that find such rows beforehand.
ALTER TABLE master_customer
    ALTER COLUMN customer_id SET NOT NULL,
    ALTER COLUMN tenant_id SET NOT NULL,
    ADD CONSTRAINT uk_master_customer UNIQUE (customer_id, tenant_id);

ALTER TABLE customer_meter_connection_request
    ALTER COLUMN customer_user_id SET NOT NULL,
    ALTER COLUMN technician_id SET NOT NULL,
    ALTER COLUMN tenant_id SET NOT NULL,
    ALTER COLUMN customer_meter_connection_id SET NOT NULL,
    ALTER COLUMN request_status SET NOT NULL,
    ADD CONSTRAINT uk_connection_request UNIQUE (tenant_id, customer_meter_connection_id);
