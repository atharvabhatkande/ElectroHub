-- This version changes no data. If existing rows break a rule, it stops for this tenant and the data stays as it is.
-- PROJECT_STATUS.md contains queries that find such rows beforehand.

-- required values
ALTER TABLE tenant_users ALTER COLUMN username SET NOT NULL;
ALTER TABLE tenant_state ALTER COLUMN state_name SET NOT NULL;
ALTER TABLE tenant_district
    ALTER COLUMN district_name SET NOT NULL,
    ALTER COLUMN state_id SET NOT NULL;
ALTER TABLE tenant_city
    ALTER COLUMN city_name SET NOT NULL,
    ALTER COLUMN district_id SET NOT NULL;
ALTER TABLE tenant_area
    ALTER COLUMN area_name SET NOT NULL,
    ALTER COLUMN city_id SET NOT NULL;
ALTER TABLE meter_type ALTER COLUMN meter_name SET NOT NULL;
ALTER TABLE customer ALTER COLUMN username SET NOT NULL;
ALTER TABLE customer_address
    ALTER COLUMN customer_id SET NOT NULL,
    ALTER COLUMN state_id SET NOT NULL,
    ALTER COLUMN district_id SET NOT NULL,
    ALTER COLUMN city_id SET NOT NULL,
    ALTER COLUMN area_id SET NOT NULL;
ALTER TABLE customer_meter_connection
    ALTER COLUMN customer_id SET NOT NULL,
    ALTER COLUMN customer_address SET NOT NULL,
    ALTER COLUMN meter_type_id SET NOT NULL,
    ALTER COLUMN connection_status SET NOT NULL;
ALTER TABLE complaint
    ALTER COLUMN customer_id SET NOT NULL,
    ALTER COLUMN customer_meter_id SET NOT NULL,
    ALTER COLUMN description SET NOT NULL,
    ALTER COLUMN complaint_status SET NOT NULL,
    ALTER COLUMN created_at SET NOT NULL,
    ADD CONSTRAINT fk_complaint_technician FOREIGN KEY (technician_id) REFERENCES public.platform_users (id);

-- no duplicates. Location names are unique inside their parent: two cities may both have a "Shivaji Nagar"
ALTER TABLE tenant_users ADD CONSTRAINT uk_tenant_users_username UNIQUE (username);
ALTER TABLE customer ADD CONSTRAINT uk_customer_username UNIQUE (username);
CREATE UNIQUE INDEX uk_tenant_state_name ON tenant_state (lower(state_name));
CREATE UNIQUE INDEX uk_tenant_district_name ON tenant_district (state_id, lower(district_name));
CREATE UNIQUE INDEX uk_tenant_city_name ON tenant_city (district_id, lower(city_name));
CREATE UNIQUE INDEX uk_tenant_area_name ON tenant_area (city_id, lower(area_name));
CREATE UNIQUE INDEX uk_meter_type_name ON meter_type (lower(meter_name));
-- one connection per address and one meter per connection
ALTER TABLE customer_meter_connection ADD CONSTRAINT uk_connection_address UNIQUE (customer_address);
ALTER TABLE customer_meter ADD CONSTRAINT uk_customer_meter_connection UNIQUE (customer_meter_connection_id);
