-- =====================================================================
-- SharePlate — Food Waste Redistribution Platform
-- MySQL 8.4 Production & Local Relational Schema
-- =====================================================================

CREATE DATABASE IF NOT EXISTS shareplate
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE shareplate;

-- 1. Users
CREATE TABLE IF NOT EXISTS users (
  id VARCHAR(36) PRIMARY KEY,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(190) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL,
  organisation VARCHAR(160),
  city VARCHAR(100) NOT NULL DEFAULT 'Bengaluru',
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uk_users_email UNIQUE (email),
  INDEX idx_users_role (role)
) ENGINE=InnoDB;

-- 2. Donor Profiles (1:1 with User)
CREATE TABLE IF NOT EXISTS donor_profiles (
  user_id VARCHAR(36) PRIMARY KEY,
  donor_type VARCHAR(60),
  contact_phone VARCHAR(25),
  address VARCHAR(255),
  CONSTRAINT fk_donor_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 3. NGO Profiles (1:1 with User)
CREATE TABLE IF NOT EXISTS ngo_profiles (
  user_id VARCHAR(36) PRIMARY KEY,
  preferred_servings INT NOT NULL DEFAULT 25,
  service_area VARCHAR(180),
  verification_reference VARCHAR(100),
  CONSTRAINT fk_ngo_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 4. Volunteer Profiles (1:1 with User)
CREATE TABLE IF NOT EXISTS volunteer_profiles (
  user_id VARCHAR(36) PRIMARY KEY,
  phone VARCHAR(25),
  service_area VARCHAR(180),
  availability_note VARCHAR(160),
  CONSTRAINT fk_volunteer_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 5. NGO Food Preferences (1:N with NGOProfile)
CREATE TABLE IF NOT EXISTS ngo_food_preferences (
  ngo_id VARCHAR(36) NOT NULL,
  category VARCHAR(80) NOT NULL,
  PRIMARY KEY (ngo_id, category),
  CONSTRAINT fk_pref_ngo FOREIGN KEY (ngo_id) REFERENCES ngo_profiles(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 6. Donations
CREATE TABLE IF NOT EXISTS donations (
  id VARCHAR(36) PRIMARY KEY,
  donor_id VARCHAR(36) NOT NULL,
  food_name VARCHAR(160) NOT NULL,
  category VARCHAR(80) NOT NULL,
  quantity_kg DECIMAL(9,2) NOT NULL,
  servings INT NOT NULL,
  prepared_at DATETIME NOT NULL,
  expires_at DATETIME NOT NULL,
  pickup_address VARCHAR(255) NOT NULL,
  description TEXT,
  photo_url VARCHAR(500),
  status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_donation_donor FOREIGN KEY (donor_id) REFERENCES users(id),
  CONSTRAINT chk_donation_qty CHECK (quantity_kg > 0),
  CONSTRAINT chk_donation_servings CHECK (servings > 0),
  CONSTRAINT chk_donation_dates CHECK (expires_at > prepared_at),
  INDEX idx_donation_status_expiry (status, expires_at),
  INDEX idx_donation_category (category),
  INDEX idx_donation_donor (donor_id)
) ENGINE=InnoDB;

-- 7. Donation Claims (Unique active claim constraint prevents concurrent duplicate claims)
CREATE TABLE IF NOT EXISTS donation_claims (
  id VARCHAR(36) PRIMARY KEY,
  donation_id VARCHAR(36) NOT NULL,
  ngo_id VARCHAR(36) NOT NULL,
  claimed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  claim_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  CONSTRAINT fk_claim_donation FOREIGN KEY (donation_id) REFERENCES donations(id),
  CONSTRAINT fk_claim_ngo FOREIGN KEY (ngo_id) REFERENCES ngo_profiles(user_id),
  CONSTRAINT uq_active_claim_per_donation UNIQUE (donation_id)
) ENGINE=InnoDB;

-- 8. Volunteer Assignments
CREATE TABLE IF NOT EXISTS volunteer_assignments (
  id VARCHAR(36) PRIMARY KEY,
  donation_id VARCHAR(36) NOT NULL,
  volunteer_id VARCHAR(36) NOT NULL,
  assigned_by VARCHAR(36) NOT NULL,
  assigned_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  assignment_status VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED',
  CONSTRAINT uk_assignment_donation UNIQUE (donation_id),
  CONSTRAINT fk_assignment_donation FOREIGN KEY (donation_id) REFERENCES donations(id),
  CONSTRAINT fk_assignment_volunteer FOREIGN KEY (volunteer_id) REFERENCES volunteer_profiles(user_id),
  CONSTRAINT fk_assignment_admin FOREIGN KEY (assigned_by) REFERENCES users(id)
) ENGINE=InnoDB;

-- 9. Pickup & Delivery Tracking
CREATE TABLE IF NOT EXISTS pickup_deliveries (
  id VARCHAR(36) PRIMARY KEY,
  assignment_id VARCHAR(36) NOT NULL,
  pickup_confirmed_at DATETIME,
  delivery_confirmed_at DATETIME,
  pickup_note VARCHAR(500),
  delivery_note VARCHAR(500),
  CONSTRAINT uk_pd_assignment UNIQUE (assignment_id),
  CONSTRAINT fk_pd_assignment FOREIGN KEY (assignment_id) REFERENCES volunteer_assignments(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 10. Activity Logs (Audit Trail)
CREATE TABLE IF NOT EXISTS activity_logs (
  id VARCHAR(36) PRIMARY KEY,
  actor_id VARCHAR(36),
  actor_name VARCHAR(120),
  actor_role VARCHAR(20),
  action VARCHAR(80) NOT NULL,
  detail VARCHAR(500) NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_activity_actor FOREIGN KEY (actor_id) REFERENCES users(id) ON DELETE SET NULL,
  INDEX idx_activity_created (created_at)
) ENGINE=InnoDB;

-- 11. Spring Session JDBC Tables (Persistent Sessions across Container Restarts)
CREATE TABLE IF NOT EXISTS SPRING_SESSION (
  PRIMARY_ID CHAR(36) NOT NULL,
  SESSION_ID CHAR(36) NOT NULL,
  CREATION_TIME BIGINT NOT NULL,
  LAST_ACCESS_TIME BIGINT NOT NULL,
  MAX_INACTIVE_INTERVAL INT NOT NULL,
  EXPIRY_TIME BIGINT NOT NULL,
  PRINCIPAL_NAME VARCHAR(100),
  CONSTRAINT SPRING_SESSION_PK PRIMARY KEY (PRIMARY_ID)
) ENGINE=InnoDB ROW_FORMAT=DYNAMIC;

CREATE UNIQUE INDEX SPRING_SESSION_IX1 ON SPRING_SESSION (SESSION_ID);
CREATE INDEX SPRING_SESSION_IX2 ON SPRING_SESSION (EXPIRY_TIME);
CREATE INDEX SPRING_SESSION_IX3 ON SPRING_SESSION (PRINCIPAL_NAME);

CREATE TABLE IF NOT EXISTS SPRING_SESSION_ATTRIBUTES (
  SESSION_PRIMARY_ID CHAR(36) NOT NULL,
  ATTRIBUTE_NAME VARCHAR(200) NOT NULL,
  ATTRIBUTE_BYTES BLOB NOT NULL,
  CONSTRAINT SPRING_SESSION_ATTRIBUTES_PK PRIMARY KEY (SESSION_PRIMARY_ID, ATTRIBUTE_NAME),
  CONSTRAINT SPRING_SESSION_ATTRIBUTES_FK FOREIGN KEY (SESSION_PRIMARY_ID) REFERENCES SPRING_SESSION(PRIMARY_ID) ON DELETE CASCADE
) ENGINE=InnoDB ROW_FORMAT=DYNAMIC;
