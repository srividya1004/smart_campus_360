CREATE TABLE IF NOT EXISTS role_assessment_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    target_role VARCHAR(60) NOT NULL,
    skill_category VARCHAR(60) NOT NULL,
    skill_name VARCHAR(100) NOT NULL,
    expected_level INT NOT NULL,
    question_order INT NOT NULL,
    prompt VARCHAR(1500) NOT NULL,
    option_a VARCHAR(400) NOT NULL,
    option_b VARCHAR(400) NOT NULL,
    option_c VARCHAR(400) NOT NULL,
    option_d VARCHAR(400) NOT NULL,
    correct_option VARCHAR(1) NOT NULL,
    explanation VARCHAR(1000) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_question_order (target_role, question_order),
    KEY idx_role_questions_role_active (target_role, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS role_gap_assessments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    target_role VARCHAR(60) NOT NULL,
    target_role_label VARCHAR(100) NOT NULL,
    overall_readiness_score DOUBLE NOT NULL,
    total_questions INT NOT NULL,
    correct_answers INT NOT NULL,
    strong_areas_summary VARCHAR(1000) NULL,
    improvement_areas_summary VARCHAR(1000) NULL,
    skill_breakdown_json TEXT NOT NULL,
    recommendations_json TEXT NOT NULL,
    assessed_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_role_gap_student_time (student_id, assessed_at),
    CONSTRAINT fk_role_gap_student FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS role_gap_assessment_answers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    assessment_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    skill_name VARCHAR(100) NOT NULL,
    selected_option VARCHAR(1) NULL,
    correct BIT(1) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_role_gap_ans_assessment (assessment_id),
    KEY idx_role_gap_ans_question (question_id),
    CONSTRAINT fk_role_gap_ans_assessment FOREIGN KEY (assessment_id) REFERENCES role_gap_assessments (id),
    CONSTRAINT fk_role_gap_ans_question FOREIGN KEY (question_id) REFERENCES role_assessment_questions (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS challenge_attempt_answers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    attempt_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    submitted_answer VARCHAR(500) NOT NULL,
    correct BIT(1) NOT NULL,
    points_earned INT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_challenge_ans_attempt (attempt_id),
    KEY idx_challenge_ans_question (question_id),
    CONSTRAINT fk_challenge_ans_attempt FOREIGN KEY (attempt_id) REFERENCES challenge_attempts (id),
    CONSTRAINT fk_challenge_ans_question FOREIGN KEY (question_id) REFERENCES challenge_questions (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
