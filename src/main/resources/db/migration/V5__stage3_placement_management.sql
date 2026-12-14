-- Stage 3 Additive Migration: Placement Management Enhancements, Private File Metadata & Targeted Student Notifications
-- Preserves all existing tables and genuine records.

ALTER TABLE `placement_companies`
    ADD COLUMN `logo_url` varchar(500) DEFAULT NULL AFTER `description`;

ALTER TABLE `placement_drives`
    ADD COLUMN `job_description` varchar(4000) DEFAULT NULL AFTER `job_role`,
    ADD COLUMN `required_skills` varchar(1000) DEFAULT NULL AFTER `job_description`,
    ADD COLUMN `soft_skills` varchar(500) DEFAULT NULL AFTER `required_skills`,
    ADD COLUMN `eligible_departments` varchar(500) DEFAULT NULL AFTER `eligible_department`,
    ADD COLUMN `eligible_semesters` varchar(100) DEFAULT NULL AFTER `eligible_semester`,
    ADD COLUMN `max_backlogs` int NOT NULL DEFAULT 0 AFTER `minimum_cgpa`,
    ADD COLUMN `package_offered` varchar(120) DEFAULT NULL AFTER `max_backlogs`,
    ADD COLUMN `job_location` varchar(120) DEFAULT NULL AFTER `package_offered`,
    ADD COLUMN `job_type` varchar(40) DEFAULT NULL AFTER `job_location`,
    ADD COLUMN `openings` int DEFAULT NULL AFTER `job_type`,
    ADD COLUMN `jd_file_name` varchar(255) DEFAULT NULL AFTER `openings`,
    ADD COLUMN `jd_stored_path` varchar(500) DEFAULT NULL AFTER `jd_file_name`,
    ADD COLUMN `jd_content_type` varchar(120) DEFAULT NULL AFTER `jd_stored_path`,
    ADD COLUMN `jd_file_size` bigint DEFAULT NULL AFTER `jd_content_type`;

ALTER TABLE `placement_applications`
    ADD COLUMN `active_backlogs` int NOT NULL DEFAULT 0 AFTER `student_cgpa`,
    ADD COLUMN `resume_file_name` varchar(255) DEFAULT NULL AFTER `status`,
    ADD COLUMN `resume_stored_path` varchar(500) DEFAULT NULL AFTER `resume_file_name`,
    ADD COLUMN `resume_content_type` varchar(120) DEFAULT NULL AFTER `resume_stored_path`,
    ADD COLUMN `resume_file_size` bigint DEFAULT NULL AFTER `resume_content_type`;

ALTER TABLE `notifications`
    ADD COLUMN `recipient_student_id` bigint DEFAULT NULL AFTER `department`,
    ADD KEY `idx_notifications_student` (`recipient_student_id`),
    ADD CONSTRAINT `fk_notifications_student` FOREIGN KEY (`recipient_student_id`) REFERENCES `students` (`id`);
