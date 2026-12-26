-- Optional, because the names of existing users are unknown. They can add it themselves with PATCH /platform/me.
ALTER TABLE platform_users
    ADD COLUMN full_name VARCHAR(100);

-- The CRM agent (or head) who added the customer to the provider. Empty for customers added before this version.
ALTER TABLE master_customer
    ADD COLUMN added_by BIGINT;
ALTER TABLE master_customer
    ADD CONSTRAINT fk_master_customer_added_by FOREIGN KEY (added_by) REFERENCES platform_users (id);
