-- Refresh tokens were stored as readable text. Now only a hash is stored.
-- TRUNCATE removes the old tokens completely, so every user has to log in again once.
TRUNCATE TABLE tenant_refresh_token;

ALTER TABLE tenant_refresh_token DROP COLUMN token;
ALTER TABLE tenant_refresh_token ADD COLUMN token_hash VARCHAR(64);
