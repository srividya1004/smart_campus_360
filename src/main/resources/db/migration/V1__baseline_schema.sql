-- Baseline schema matching existing Smart Campus 360 MySQL 8 database.
-- Executed only on fresh empty databases; existing databases baseline at V1 safely via Flyway.

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    email VARCHAR(150) NOT NULL,
    enabled BIT(1) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    password VARCHAR(100) NOT NULL,
    role ENUM('ADMIN','FACULTY','STUDENT') NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    username VARCHAR(80) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UK6dotkott2kjsp8vw4d0m25fb7 (email),
    UNIQUE KEY UKr43af9ap4edm43mmtq01oddj6 (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS students (
    id BIGINT NOT NULL AUTO_INCREMENT,
    department VARCHAR(255) DEFAULT NULL,
    email VARCHAR(255) NOT NULL,
    joining_date DATE DEFAULT NULL,
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(255) DEFAULT NULL,
    roll_number VARCHAR(255) NOT NULL,
    semester INT DEFAULT NULL,
    user_id BIGINT DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UKe2rndfrsx22acpq2ty1caeuyw (email),
    UNIQUE KEY UKkmd86jf46110c60b412tjt2bg (roll_number),
    UNIQUE KEY UKg4fwvutq09fjdlb4bb0byp7t (user_id),
    CONSTRAINT FKdt1cjx5ve5bdabmuuf3ibrwaq FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS faculty (
    id BIGINT NOT NULL AUTO_INCREMENT,
    department VARCHAR(100) NOT NULL,
    designation VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    faculty_id VARCHAR(50) NOT NULL,
    joining_date DATE DEFAULT NULL,
    name VARCHAR(120) NOT NULL,
    phone VARCHAR(20) DEFAULT NULL,
    status ENUM('ACTIVE','INACTIVE') NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UKeivw7fxg6ss3qdh80ew3ol3u9 (email),
    UNIQUE KEY UKh45os1soh4h15364vtia24jpo (faculty_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS attendance (
    id BIGINT NOT NULL AUTO_INCREMENT,
    attendance_date DATE NOT NULL,
    status ENUM('ABSENT','LATE','PRESENT') NOT NULL,
    subject VARCHAR(120) NOT NULL,
    faculty_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_attendance_student_subject_date (student_id, subject, attendance_date),
    KEY FKplkcyrdnijalruk594t9pyr2c (faculty_id),
    CONSTRAINT FK7121lveuhtmu9wa6m90ayd5yg FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT FKplkcyrdnijalruk594t9pyr2c FOREIGN KEY (faculty_id) REFERENCES faculty (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS timetable_entries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    classroom VARCHAR(60) NOT NULL,
    day_of_week ENUM('FRIDAY','MONDAY','SATURDAY','SUNDAY','THURSDAY','TUESDAY','WEDNESDAY') NOT NULL,
    department VARCHAR(100) NOT NULL,
    end_time TIME NOT NULL,
    section VARCHAR(20) NOT NULL,
    semester INT NOT NULL,
    start_time TIME NOT NULL,
    subject VARCHAR(120) NOT NULL,
    faculty_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY FK4sb5fnd83xy2natr3k7lo4p4r (faculty_id),
    CONSTRAINT FK4sb5fnd83xy2natr3k7lo4p4r FOREIGN KEY (faculty_id) REFERENCES faculty (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS examinations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    department VARCHAR(100) NOT NULL,
    end_time TIME NOT NULL,
    exam_date DATE NOT NULL,
    exam_name VARCHAR(150) NOT NULL,
    maximum_marks INT NOT NULL,
    passing_marks INT NOT NULL,
    semester INT NOT NULL,
    start_time TIME NOT NULL,
    subject VARCHAR(120) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS exam_results (
    id BIGINT NOT NULL AUTO_INCREMENT,
    entered_by VARCHAR(100) DEFAULT NULL,
    marks_obtained DOUBLE NOT NULL,
    percentage DOUBLE NOT NULL,
    result_status ENUM('FAIL','PASS') NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    exam_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_exam_result_exam_student (exam_id, student_id),
    KEY FKr7qgl670f47u65kkdm8ex5119 (student_id),
    CONSTRAINT FKkc5tdlsnqos0313kf2056o45x FOREIGN KEY (exam_id) REFERENCES examinations (id),
    CONSTRAINT FKr7qgl670f47u65kkdm8ex5119 FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS placement_companies (
    id BIGINT NOT NULL AUTO_INCREMENT,
    company_name VARCHAR(150) NOT NULL,
    description VARCHAR(1000) DEFAULT NULL,
    location VARCHAR(120) NOT NULL,
    website VARCHAR(250) DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UKb3uvtxbl5m8am4iv6fubtr5u3 (company_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS placement_drives (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_deadline DATE NOT NULL,
    drive_date DATE NOT NULL,
    eligibility_criteria VARCHAR(500) NOT NULL,
    eligible_department VARCHAR(100) NOT NULL,
    eligible_semester INT NOT NULL,
    job_role VARCHAR(150) NOT NULL,
    minimum_cgpa DOUBLE NOT NULL,
    status ENUM('CLOSED','COMPLETED','OPEN') NOT NULL,
    company_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY FKh3v0eshx5yiqwcdrjmj0hmdjw (company_id),
    CONSTRAINT FKh3v0eshx5yiqwcdrjmj0hmdjw FOREIGN KEY (company_id) REFERENCES placement_companies (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS placement_applications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_date DATE NOT NULL,
    status ENUM('APPLIED','REJECTED','SELECTED','SHORTLISTED') NOT NULL,
    student_cgpa DOUBLE NOT NULL,
    drive_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_placement_app_student_drive (student_id, drive_id),
    KEY FKem1gqfbymacyvoiu9x4kjvebr (drive_id),
    CONSTRAINT FKem1gqfbymacyvoiu9x4kjvebr FOREIGN KEY (drive_id) REFERENCES placement_drives (id),
    CONSTRAINT FKrmerwldye1e2y438g6yp1qtou FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS drive_skill_requirements (
    id BIGINT NOT NULL AUTO_INCREMENT,
    mandatory BIT(1) NOT NULL,
    required_level INT NOT NULL,
    skill_category ENUM('APTITUDE_PROBLEM_SOLVING','COMMUNICATION','DATABASE_SKILLS','INTERVIEW_PREPARATION','PROGRAMMING_LANGUAGES','TECHNICAL_SKILLS') NOT NULL,
    skill_name VARCHAR(100) NOT NULL,
    updated_by VARCHAR(100) DEFAULT NULL,
    drive_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_drive_skill_cat_name (drive_id, skill_category, skill_name),
    CONSTRAINT FK3xnojqx1fkiyxrx3loks8kv95 FOREIGN KEY (drive_id) REFERENCES placement_drives (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS student_skill_assessments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    last_assessed_date DATE NOT NULL,
    notes VARCHAR(500) DEFAULT NULL,
    proficiency_level INT NOT NULL,
    skill_category ENUM('APTITUDE_PROBLEM_SOLVING','COMMUNICATION','DATABASE_SKILLS','INTERVIEW_PREPARATION','PROGRAMMING_LANGUAGES','TECHNICAL_SKILLS') NOT NULL,
    skill_name VARCHAR(100) NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_skill_cat_name (student_id, skill_category, skill_name),
    CONSTRAINT FKqsjt6r0ibbqcxcb98mmkqex5x FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS learning_resources (
    id BIGINT NOT NULL AUTO_INCREMENT,
    active BIT(1) NOT NULL,
    cost_type ENUM('FREE','FREEMIUM','PAID','UNSPECIFIED') NOT NULL,
    created_by VARCHAR(100) DEFAULT NULL,
    description VARCHAR(1000) NOT NULL,
    platform VARCHAR(100) NOT NULL,
    practice_exercise VARCHAR(500) DEFAULT NULL,
    resource_type ENUM('COURSE','DOCUMENTATION','PRACTICE','TUTORIAL','VIDEO') NOT NULL,
    skill_category ENUM('APTITUDE_PROBLEM_SOLVING','COMMUNICATION','DATABASE_SKILLS','INTERVIEW_PREPARATION','PROGRAMMING_LANGUAGES','TECHNICAL_SKILLS') NOT NULL,
    skill_topic VARCHAR(100) NOT NULL,
    target_level ENUM('ADVANCED','BEGINNER','INTERMEDIATE') NOT NULL,
    title VARCHAR(180) NOT NULL,
    url VARCHAR(500) NOT NULL,
    verified_starter BIT(1) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS student_resource_progress (
    id BIGINT NOT NULL AUTO_INCREMENT,
    completed_date DATE DEFAULT NULL,
    started_date DATE DEFAULT NULL,
    status ENUM('COMPLETED','IN_PROGRESS','NOT_STARTED') NOT NULL,
    student_notes VARCHAR(500) DEFAULT NULL,
    updated_date DATE NOT NULL,
    resource_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_resource_progress (student_id, resource_id),
    KEY FKta9ilmk27arubpt597w0geuk0 (resource_id),
    CONSTRAINT FKp8w8j3b4n7m2n5rspyj0m61wa FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT FKta9ilmk27arubpt597w0geuk0 FOREIGN KEY (resource_id) REFERENCES learning_resources (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS skill_challenges (
    id BIGINT NOT NULL AUTO_INCREMENT,
    active BIT(1) NOT NULL,
    challenge_type ENUM('CODING_EXERCISE','QUIZ') NOT NULL,
    created_by VARCHAR(100) DEFAULT NULL,
    created_date DATE NOT NULL,
    daily_challenge BIT(1) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    difficulty ENUM('ADVANCED','BEGINNER','INTERMEDIATE') NOT NULL,
    skill_category ENUM('APTITUDE_PROBLEM_SOLVING','COMMUNICATION','DATABASE_SKILLS','INTERVIEW_PREPARATION','PROGRAMMING_LANGUAGES','TECHNICAL_SKILLS') NOT NULL,
    skill_topic VARCHAR(100) NOT NULL,
    time_limit_minutes INT DEFAULT NULL,
    title VARCHAR(180) NOT NULL,
    xp_reward INT NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS challenge_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code_snippet VARCHAR(2000) DEFAULT NULL,
    correct_option VARCHAR(1) DEFAULT NULL,
    expected_output_hint VARCHAR(500) DEFAULT NULL,
    expected_text_answer VARCHAR(500) DEFAULT NULL,
    explanation VARCHAR(1000) NOT NULL,
    option_a VARCHAR(400) DEFAULT NULL,
    option_b VARCHAR(400) DEFAULT NULL,
    option_c VARCHAR(400) DEFAULT NULL,
    option_d VARCHAR(400) DEFAULT NULL,
    points INT NOT NULL,
    prompt VARCHAR(1500) NOT NULL,
    question_order INT NOT NULL,
    sample_input VARCHAR(500) DEFAULT NULL,
    challenge_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY FK52kqm0q50br5xqobjd3pt5575 (challenge_id),
    CONSTRAINT FK52kqm0q50br5xqobjd3pt5575 FOREIGN KEY (challenge_id) REFERENCES skill_challenges (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS challenge_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    accuracy_percentage DOUBLE NOT NULL,
    correct_count INT NOT NULL,
    max_score INT NOT NULL,
    passed BIT(1) NOT NULL,
    score_earned INT NOT NULL,
    submitted_at DATETIME(6) NOT NULL,
    submitted_date DATE NOT NULL,
    time_taken_seconds INT DEFAULT NULL,
    total_questions INT NOT NULL,
    xp_awarded INT NOT NULL,
    challenge_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY FK9055xpj3dlrpk2rdv978wmeei (challenge_id),
    KEY FK9i61flibjbsxvvcoxq7egcqn3 (student_id),
    CONSTRAINT FK9055xpj3dlrpk2rdv978wmeei FOREIGN KEY (challenge_id) REFERENCES skill_challenges (id),
    CONSTRAINT FK9i61flibjbsxvvcoxq7egcqn3 FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS student_badges (
    id BIGINT NOT NULL AUTO_INCREMENT,
    badge_code VARCHAR(60) NOT NULL,
    badge_name VARCHAR(120) NOT NULL,
    description VARCHAR(300) NOT NULL,
    earned_date DATE NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_badge_code (student_id, badge_code),
    CONSTRAINT FKtciahqu1w23ccrula5smx9i73 FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_by VARCHAR(100) NOT NULL,
    created_date DATE NOT NULL,
    department VARCHAR(100) DEFAULT NULL,
    expiry_date DATE NOT NULL,
    message VARCHAR(2000) NOT NULL,
    target_role ENUM('ADMIN','ALL','FACULTY','STUDENT') NOT NULL,
    title VARCHAR(180) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS leave_applications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    admin_remarks VARCHAR(500) DEFAULT NULL,
    applicant_role ENUM('FACULTY','STUDENT') NOT NULL,
    applied_date DATE NOT NULL,
    end_date DATE NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    review_date DATE DEFAULT NULL,
    start_date DATE NOT NULL,
    status ENUM('APPROVED','PENDING','REJECTED') NOT NULL,
    applicant_user_id BIGINT NOT NULL,
    reviewed_by_user_id BIGINT DEFAULT NULL,
    PRIMARY KEY (id),
    KEY FKhwekg9fyoh6x34rdwg4tx9n6l (applicant_user_id),
    KEY FKoxrorqng41jp9jlmfqwmm8jrj (reviewed_by_user_id),
    CONSTRAINT FKhwekg9fyoh6x34rdwg4tx9n6l FOREIGN KEY (applicant_user_id) REFERENCES users (id),
    CONSTRAINT FKoxrorqng41jp9jlmfqwmm8jrj FOREIGN KEY (reviewed_by_user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

