ALTER TABLE customer_meter_connection_request
    ADD COLUMN tenant_id VARCHAR(255);

ALTER TABLE customer_meter_connection_request
    ADD COLUMN customer_meter_connection_id BIGINT;

ALTER TABLE customer_meter_connection_request
    ADD COLUMN assigned_by BIGINT;

ALTER TABLE customer_meter_connection_request
    ADD CONSTRAINT FK_CMCR_ASSIGNED_BY
        FOREIGN KEY (assigned_by)
            REFERENCES platform_users(id);


ALTER TABLE customer_meter_connection_request
    DROP COLUMN customer_address_id;