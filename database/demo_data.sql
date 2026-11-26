-- =====================================================================
-- SharePlate — Demonstration Seed Data (MySQL 8.4)
-- NOTE: Demo passwords are for local academic demonstration ONLY.
--       Change or remove these accounts before any production deployment!
--       BCrypt hashes below correspond to:
--         donor123, ngo123, volunteer123, admin123
-- =====================================================================

USE shareplate;

INSERT IGNORE INTO users (id, full_name, email, password_hash, role, organisation, city, enabled) VALUES
('u-donor-001', 'Aarav Sharma', 'donor@shareplate.demo', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'DONOR', 'GreenLeaf Bistro', 'Bengaluru', TRUE),
('u-ngo-001', 'Meera Nair', 'ngo@shareplate.demo', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'NGO', 'HopeKitchen Foundation', 'Bengaluru', TRUE),
('u-vol-001', 'Rohan Verma', 'volunteer@shareplate.demo', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'VOLUNTEER', 'SharePlate Fleet', 'Bengaluru', TRUE),
('u-admin-001', 'Priya Krishnan', 'admin@shareplate.demo', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ADMIN', 'SharePlate Operations', 'Bengaluru', TRUE);

INSERT IGNORE INTO donor_profiles (user_id, donor_type, contact_phone, address) VALUES
('u-donor-001', 'Restaurant', '+91-9845011223', 'Indiranagar 100ft Road, Bengaluru');

INSERT IGNORE INTO ngo_profiles (user_id, preferred_servings, service_area, verification_reference) VALUES
('u-ngo-001', 40, 'Indiranagar, Koramangala, HSR Layout, Bengaluru', 'KA-NGO-2025-8841');

INSERT IGNORE INTO ngo_food_preferences (ngo_id, category) VALUES
('u-ngo-001', 'Prepared Meals'),
('u-ngo-001', 'Bakery & Bread');

INSERT IGNORE INTO volunteer_profiles (user_id, phone, service_area, availability_note) VALUES
('u-vol-001', '+91-9900112233', 'Central & East Bengaluru', 'Available 09:00 - 21:00 IST');
