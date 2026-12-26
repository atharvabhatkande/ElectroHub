-- A new state, district or city remembers which invitation belongs to it,
-- so the invited head can be linked to it when they register.
ALTER TABLE invitation
    ADD COLUMN state_id BIGINT;

ALTER TABLE invitation
    ADD COLUMN district_id BIGINT;

ALTER TABLE invitation
    ADD COLUMN city_id BIGINT;

ALTER TABLE invitation
    ADD CONSTRAINT fk_invitation_on_state FOREIGN KEY (state_id) REFERENCES state (id);

ALTER TABLE invitation
    ADD CONSTRAINT fk_invitation_on_district FOREIGN KEY (district_id) REFERENCES district (id);

ALTER TABLE invitation
    ADD CONSTRAINT fk_invitation_on_city FOREIGN KEY (city_id) REFERENCES city (id);

-- Who invited this user. Lets a city head find a technician who has no service area yet.
-- Empty for users who registered before this version.
ALTER TABLE platform_users
    ADD COLUMN invited_by BIGINT;

ALTER TABLE platform_users
    ADD CONSTRAINT fk_platform_users_on_invited_by FOREIGN KEY (invited_by) REFERENCES platform_users (id);
