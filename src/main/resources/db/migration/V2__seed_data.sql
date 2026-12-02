-- Realistic seed data for local/demo use.
-- Password hash below is a BCrypt hash of "Password123!" (cost 10), usable for all seeded users.

INSERT INTO organizations (name, slug) VALUES
    ('Acme Logistics', 'acme-logistics'),
    ('Northwind Transport', 'northwind-transport');

INSERT INTO users (organization_id, email, password_hash, full_name, role) VALUES
    (1, 'admin@acme.test',      '$2a$10$DowQeXXZ0xw0k1k8zQeXXeB1h0D5m8p0YkYV7h0kqj1cUO3m9r9S2', 'Alice Admin',      'ADMINISTRATOR'),
    (1, 'manager@acme.test',    '$2a$10$DowQeXXZ0xw0k1k8zQeXXeB1h0D5m8p0YkYV7h0kqj1cUO3m9r9S2', 'Mia Manager',      'FLEET_MANAGER'),
    (1, 'dispatch@acme.test',   '$2a$10$DowQeXXZ0xw0k1k8zQeXXeB1h0D5m8p0YkYV7h0kqj1cUO3m9r9S2', 'Dan Dispatcher',   'DISPATCHER'),
    (1, 'viewer@acme.test',     '$2a$10$DowQeXXZ0xw0k1k8zQeXXeB1h0D5m8p0YkYV7h0kqj1cUO3m9r9S2', 'Vera Viewer',      'VIEWER'),
    (2, 'admin@northwind.test', '$2a$10$DowQeXXZ0xw0k1k8zQeXXeB1h0D5m8p0YkYV7h0kqj1cUO3m9r9S2', 'Noah Admin',       'ADMINISTRATOR');

INSERT INTO vehicles (organization_id, vin, license_plate, make, model, year, vehicle_type, status, odometer_km, insurance_expiry, registration_expiry) VALUES
    (1, '1HGCM82633A004352', 'ACM-001', 'Ford',     'Transit',  2021, 'VAN',     'AVAILABLE', 48210.5, CURRENT_DATE + INTERVAL '20 days', CURRENT_DATE + INTERVAL '200 days'),
    (1, '2FTRX18W1XCA12345', 'ACM-002', 'Freightliner', 'M2 106', 2019, 'TRUCK', 'AVAILABLE', 132880.0, CURRENT_DATE + INTERVAL '5 days',  CURRENT_DATE + INTERVAL '90 days'),
    (1, '3VWFE21C04M000321', 'ACM-003', 'Toyota',   'Hiace',    2022, 'VAN',     'IN_MAINTENANCE', 15032.0, CURRENT_DATE + INTERVAL '365 days', CURRENT_DATE + INTERVAL '365 days'),
    (2, '1FDWE35F0NA123456', 'NW-101',  'Mercedes', 'Sprinter', 2020, 'VAN',     'AVAILABLE', 70020.0, CURRENT_DATE + INTERVAL '45 days', CURRENT_DATE + INTERVAL '400 days');

INSERT INTO drivers (organization_id, full_name, phone, email, license_number, license_expiry, availability, current_vehicle_id) VALUES
    (1, 'Carlos Rivera', '+1-555-0101', 'carlos@acme.test', 'DL-AC-001', CURRENT_DATE + INTERVAL '400 days', 'AVAILABLE', NULL),
    (1, 'Fatima Noor',   '+1-555-0102', 'fatima@acme.test', 'DL-AC-002', CURRENT_DATE + INTERVAL '10 days',  'AVAILABLE', NULL),
    (1, 'James Lee',     '+1-555-0103', 'james@acme.test',  'DL-AC-003', CURRENT_DATE + INTERVAL '250 days', 'OFF_DUTY', NULL),
    (2, 'Priya Shah',    '+1-555-0201', 'priya@northwind.test', 'DL-NW-001', CURRENT_DATE + INTERVAL '300 days', 'AVAILABLE', NULL);

INSERT INTO trips (organization_id, vehicle_id, driver_id, origin, destination, planned_distance_km, status, scheduled_start, scheduled_end) VALUES
    (1, 1, 1, 'Warehouse A', 'Downtown Depot', 18.4, 'COMPLETED', now() - INTERVAL '2 days', now() - INTERVAL '2 days' + INTERVAL '1 hour'),
    (1, 2, 2, 'Port Terminal', 'Distribution Center', 64.2, 'SCHEDULED', now() + INTERVAL '1 day', now() + INTERVAL '1 day' + INTERVAL '3 hours');

INSERT INTO maintenance_records (organization_id, vehicle_id, maintenance_type, description, status, scheduled_date, odometer_at_service, cost, next_due_odometer, next_due_date) VALUES
    (1, 3, 'OIL_CHANGE', 'Routine oil and filter change', 'IN_PROGRESS', CURRENT_DATE, 15032.0, 85.00, 20032.0, CURRENT_DATE + INTERVAL '90 days'),
    (1, 1, 'TIRE_ROTATION', 'Scheduled tire rotation', 'COMPLETED', CURRENT_DATE - INTERVAL '30 days', 46000.0, 60.00, 56000.0, CURRENT_DATE + INTERVAL '60 days');

INSERT INTO fuel_entries (organization_id, vehicle_id, driver_id, purchased_at, quantity_liters, cost, odometer_km, station_name) VALUES
    (1, 1, 1, now() - INTERVAL '3 days', 55.2, 92.40, 48100.0, 'Shell - Main St'),
    (1, 2, 2, now() - INTERVAL '1 days', 140.0, 231.00, 132700.0, 'BP - Harbor Rd');

INSERT INTO expense_entries (organization_id, vehicle_id, expense_type, amount, incurred_at, note) VALUES
    (1, 1, 'TOLL', 4.50, now() - INTERVAL '3 days', 'Bridge toll'),
    (1, 2, 'PARKING', 12.00, now() - INTERVAL '1 days', 'Depot overnight parking');
