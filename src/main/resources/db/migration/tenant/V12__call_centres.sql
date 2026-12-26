-- A call centre (BPO) belongs to one state. Its staff handle the complaints of the areas assigned to them.
-- Both tables were never used before this version.
ALTER TABLE bpo ALTER COLUMN state_id SET NOT NULL;
ALTER TABLE bpo ALTER COLUMN bpo_name SET NOT NULL;
ALTER TABLE bpo ALTER COLUMN is_active SET NOT NULL;
ALTER TABLE bpo ADD CONSTRAINT uk_bpo_state UNIQUE (state_id);

ALTER TABLE bpo_area ALTER COLUMN bpo_id SET NOT NULL;
ALTER TABLE bpo_area ALTER COLUMN area_id SET NOT NULL;
ALTER TABLE bpo_area ADD COLUMN staff_id BIGINT NOT NULL;
ALTER TABLE bpo_area ADD CONSTRAINT fk_bpo_area_on_staff FOREIGN KEY (staff_id) REFERENCES tenant_users (id);
ALTER TABLE bpo_area ADD CONSTRAINT uk_bpo_area UNIQUE (staff_id, area_id);
