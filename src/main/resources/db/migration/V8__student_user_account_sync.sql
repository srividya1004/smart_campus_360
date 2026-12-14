UPDATE students s
JOIN users u ON (LOWER(s.email) = LOWER(u.email) OR LOWER(s.roll_number) = LOWER(u.username))
    AND u.role = 'STUDENT'
LEFT JOIN students linked ON linked.user_id = u.id
SET s.user_id = u.id
WHERE s.user_id IS NULL
  AND linked.id IS NULL;
