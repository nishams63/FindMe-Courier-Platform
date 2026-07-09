ALTER TABLE agent_profiles ADD COLUMN created_by UUID;
ALTER TABLE agent_profiles ADD COLUMN updated_by UUID;
ALTER TABLE agent_profiles ADD COLUMN is_deleted BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE agent_profiles ADD COLUMN version BIGINT;
ALTER TABLE agent_profiles DROP COLUMN IF EXISTS deleted;
