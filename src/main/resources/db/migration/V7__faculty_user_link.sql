ALTER TABLE faculty
    ADD COLUMN user_id BIGINT NULL,
    ADD CONSTRAINT uk_faculty_user UNIQUE (user_id),
    ADD CONSTRAINT fk_faculty_user FOREIGN KEY (user_id) REFERENCES users (id);

UPDATE faculty f
JOIN users u ON LOWER(f.email) = LOWER(u.email) AND u.role = 'FACULTY'
SET f.user_id = u.id
WHERE f.user_id IS NULL;
