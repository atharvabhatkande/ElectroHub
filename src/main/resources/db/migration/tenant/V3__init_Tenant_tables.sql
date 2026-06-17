ALTER TABLE customer_meter
    DROP COLUMN connection_id;

ALTER TABLE customer_meter
    ADD customer_id BIGINT;

ALTER TABLE customer_meter
    ADD CONSTRAINT FK_CUSTOMER_METER_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES customer (id);


