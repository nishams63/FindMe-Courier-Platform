CREATE TABLE agent_profiles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OFFLINE',
    vehicle_type VARCHAR(50),
    vehicle_registration_number VARCHAR(50),
    current_latitude DECIMAL(10, 8),
    current_longitude DECIMAL(11, 8),
    last_location_update TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_agent_profile_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT uk_agent_profile_user UNIQUE (user_id)
);

ALTER TABLE users ADD COLUMN fcm_token VARCHAR(255);
