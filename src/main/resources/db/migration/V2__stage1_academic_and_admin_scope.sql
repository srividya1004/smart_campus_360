-- Stage 1 additive migration: Department Admin scoping, student section, marks columns, and academic structure tables.

ALTER TABLE users
    ADD COLUMN department VARCHAR(100) NULL AFTER role;

ALTER TABLE students
    ADD COLUMN section VARCHAR(20) NULL AFTER semester;

ALTER TABLE exam_results
    ADD COLUMN internal_marks DOUBLE NULL AFTER marks_obtained,
    ADD COLUMN external_marks DOUBLE NULL AFTER internal_marks;

CREATE TABLE IF NOT EXISTS academic_departments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(120) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_academic_dept_code (code),
    UNIQUE KEY uk_academic_dept_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS subjects (
    id BIGINT NOT NULL AUTO_INCREMENT,
    subject_code VARCHAR(40) NOT NULL,
    subject_name VARCHAR(150) NOT NULL,
    department VARCHAR(100) NOT NULL,
    semester INT NOT NULL,
    credits INT DEFAULT NULL,
    max_internal_marks INT NOT NULL DEFAULT 30,
    max_external_marks INT NOT NULL DEFAULT 70,
    active BIT(1) NOT NULL DEFAULT b'1',
    PRIMARY KEY (id),
    UNIQUE KEY uk_subject_code (subject_code),
    KEY idx_subject_dept_sem (department, semester)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS faculty_subject_assignments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    faculty_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    section VARCHAR(20) NOT NULL DEFAULT 'A',
    academic_year VARCHAR(20) DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_faculty_subject_section (faculty_id, subject_id, section),
    KEY idx_fsa_subject (subject_id),
    CONSTRAINT fk_fsa_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id),
    CONSTRAINT fk_fsa_subject FOREIGN KEY (subject_id) REFERENCES subjects (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS student_subject_enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    section VARCHAR(20) DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_subject (student_id, subject_id),
    KEY idx_sse_subject (subject_id),
    CONSTRAINT fk_sse_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_sse_subject FOREIGN KEY (subject_id) REFERENCES subjects (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

