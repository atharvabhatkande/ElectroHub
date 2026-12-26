-- This migration changes no data. If existing rows break a rule, it stops, nothing is changed and the
-- application does not start. PROJECT_STATUS.md has queries that find such rows beforehand.

ALTER TABLE platform_users
    ALTER COLUMN username SET NOT NULL;

ALTER TABLE tenant
    ALTER COLUMN provider_name SET NOT NULL;

ALTER TABLE tenant
    ALTER COLUMN schema_name SET NOT NULL;

ALTER TABLE state
    ALTER COLUMN state_name SET NOT NULL;

ALTER TABLE district
    ALTER COLUMN district_name SET NOT NULL;

ALTER TABLE district
    ALTER COLUMN state_id SET NOT NULL;

ALTER TABLE city
    ALTER COLUMN city_name SET NOT NULL;

ALTER TABLE city
    ALTER COLUMN district_id SET NOT NULL;

ALTER TABLE area
    ALTER COLUMN area_name SET NOT NULL;

ALTER TABLE area
    ALTER COLUMN city_id SET NOT NULL;

ALTER TABLE service_area
    ALTER COLUMN employee_id SET NOT NULL;

ALTER TABLE service_area
    ALTER COLUMN area_id SET NOT NULL;

ALTER TABLE portfolio
    ALTER COLUMN tenant_id SET NOT NULL;

ALTER TABLE portfolio
    ALTER COLUMN sales_user_id SET NOT NULL;

ALTER TABLE platform_users
    ADD CONSTRAINT uk_platform_users_username UNIQUE (username);

ALTER TABLE tenant
    ADD CONSTRAINT uk_tenant_schema_name UNIQUE (schema_name);

-- lower(...) makes 'Pune' and 'pune' the same name
CREATE UNIQUE INDEX uk_tenant_provider_name ON tenant (lower(provider_name));

-- A name must be unique inside its parent only: two states may both have a city with the same name.
CREATE UNIQUE INDEX uk_state_name ON state (lower(state_name));

CREATE UNIQUE INDEX uk_district_name_in_state ON district (state_id, lower(district_name));

CREATE UNIQUE INDEX uk_city_name_in_district ON city (district_id, lower(city_name));

CREATE UNIQUE INDEX uk_area_name_in_city ON area (city_id, lower(area_name));

-- One assignment per employee and area, and one portfolio entry per tenant and sales person.
ALTER TABLE service_area
    ADD CONSTRAINT uk_service_area_employee_area UNIQUE (employee_id, area_id);

ALTER TABLE portfolio
    ADD CONSTRAINT uk_portfolio_tenant_sales_user UNIQUE (tenant_id, sales_user_id);
