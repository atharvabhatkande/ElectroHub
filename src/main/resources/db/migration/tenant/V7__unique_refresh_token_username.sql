-- One refresh token per user. The table was never written to before this version.
ALTER TABLE tenant_refresh_token
    ADD CONSTRAINT uk_tenant_refresh_token_username UNIQUE (username);
