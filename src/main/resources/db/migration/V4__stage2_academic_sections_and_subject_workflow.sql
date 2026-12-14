-- Stage 2 Additive Migration: Academic Sections & Subject-Linked Attendance / Examinations
-- Strictly additive: preserves all existing tables and genuine records.

CREATE TABLE IF NOT EXISTS `academic_sections` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `department` varchar(100) NOT NULL,
  `semester` int NOT NULL,
  `section_name` varchar(20) NOT NULL,
  `active` bit(1) NOT NULL DEFAULT b'1',
  `created_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_academic_section_dept_sem_name` (`department`, `semester`, `section_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE `attendance`
    ADD COLUMN `subject_id` bigint DEFAULT NULL AFTER `subject`,
    ADD COLUMN `section` varchar(20) DEFAULT NULL AFTER `subject_id`,
    ADD KEY `idx_attendance_subject` (`subject_id`),
    ADD CONSTRAINT `fk_attendance_subject` FOREIGN KEY (`subject_id`) REFERENCES `subjects` (`id`);

ALTER TABLE `examinations`
    ADD COLUMN `subject_id` bigint DEFAULT NULL AFTER `subject`,
    ADD KEY `idx_exam_subject` (`subject_id`),
    ADD CONSTRAINT `fk_exam_subject` FOREIGN KEY (`subject_id`) REFERENCES `subjects` (`id`);
