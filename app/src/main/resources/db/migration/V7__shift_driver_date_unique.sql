-- Prevent a driver from being scheduled more than once on the same date.
-- The vehicle-date constraint (uq_shifts_vehicle_date) already exists from V3.
ALTER TABLE shifts
    ADD CONSTRAINT uq_driver_shift_date UNIQUE (driver_id, shift_date);
