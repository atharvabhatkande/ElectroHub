-- Onboarding created lower-case schemas but stored the name as typed (tenant_MSEB instead of tenant_mseb).
UPDATE tenant
SET schema_name = lower(schema_name)
WHERE schema_name <> lower(schema_name);

-- One refresh token per user. The table was never written to before this version.
ALTER TABLE refresh_token
    ADD CONSTRAINT uk_refresh_token_username UNIQUE (username);
