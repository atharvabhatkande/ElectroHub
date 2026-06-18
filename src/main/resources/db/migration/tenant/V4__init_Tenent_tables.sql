ALTER TABLE customer_meter
    ADD COLUMN customer_meter_connection_id BIGINT;

ALTER TABLE customer_meter
    ADD CONSTRAINT FK_CUSTOMER_METER_CONNECTION
        FOREIGN KEY (customer_meter_connection_id)
            REFERENCES customer_meter_connection(id);

ALTER TABLE customer_meter
    ADD CONSTRAINT UK_CUSTOMER_METER_METER_NO
        UNIQUE (meter_no);

ALTER TABLE meter_reading
    ADD COLUMN previous_reading BIGINT;

ALTER TABLE meter_reading
    ADD COLUMN current_reading BIGINT;

ALTER TABLE meter_reading
    DROP COLUMN units_consumed;


ALTER TABLE meter_reading_photo
    ADD COLUMN meter_reading_id BIGINT;

ALTER TABLE meter_reading_photo
    ADD CONSTRAINT FK_METER_READING_PHOTO
        FOREIGN KEY (meter_reading_id)
            REFERENCES meter_reading(id);


ALTER TABLE customer
    ADD COLUMN mobile_no VARCHAR(20);

ALTER TABLE customer
    ADD COLUMN is_active BOOLEAN DEFAULT TRUE;


ALTER TABLE customer_address
    ADD COLUMN address_line VARCHAR(500);

ALTER TABLE customer_address
    ADD COLUMN landmark VARCHAR(255);

ALTER TABLE bill
    ADD COLUMN units_consumed BIGINT;

ALTER TABLE bill
    ADD COLUMN rate_per_unit DOUBLE PRECISION;

ALTER TABLE bill
    ADD COLUMN fixed_charge DOUBLE PRECISION;


ALTER TABLE bill
    ADD COLUMN bill_number VARCHAR(100);

ALTER TABLE bill
    ADD COLUMN paid_at TIMESTAMP WITHOUT TIME ZONE;


ALTER TABLE bill
    ADD CONSTRAINT UK_BILL_READING
        UNIQUE (meter_reading_id);

