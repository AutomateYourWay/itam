ALTER TABLE users
    DROP CONSTRAINT IF EXISTS users_role_check;

ALTER TABLE users
    ADD CONSTRAINT users_role_check
        CHECK (role IN ('OWNER', 'ADMIN', 'TECHNICIAN', 'AUDITOR', 'EMPLOYEE'));

UPDATE users
SET role = 'TECHNICIAN'
WHERE role = 'MANAGER';

UPDATE users
SET role = 'OWNER'
WHERE role = 'ADMIN';
