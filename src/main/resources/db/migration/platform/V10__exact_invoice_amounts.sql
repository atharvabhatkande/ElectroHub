-- Money is stored as an exact decimal number. The existing amounts keep their value.
ALTER TABLE tenant_billing ALTER COLUMN amount TYPE NUMERIC;
