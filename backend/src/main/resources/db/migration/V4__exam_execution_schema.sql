-- NQT MASTER - Phase 4: User Responses, Proctor Events & Attempt Execution State

ALTER TABLE exam_attempts
    ADD COLUMN active_section_order INT NOT NULL DEFAULT 1 AFTER status,
    ADD COLUMN tab_switch_count INT NOT NULL DEFAULT 0 AFTER accuracy_pct,
    ADD COLUMN focus_loss_count INT NOT NULL DEFAULT 0 AFTER tab_switch_count;

CREATE TABLE IF NOT EXISTS user_responses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    attempt_id BIGINT NOT NULL,
    exam_question_id BIGINT NOT NULL,
    selected_option_id BIGINT NULL,
    marked_for_review BOOLEAN NOT NULL DEFAULT FALSE,
    visited BOOLEAN NOT NULL DEFAULT FALSE,
    time_spent_seconds INT NOT NULL DEFAULT 0,
    is_correct BOOLEAN NULL,
    marks_awarded DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    answered_at TIMESTAMP NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_responses_attempt FOREIGN KEY (attempt_id) REFERENCES exam_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_responses_exam_question FOREIGN KEY (exam_question_id) REFERENCES exam_questions (id) ON DELETE CASCADE,
    UNIQUE KEY uk_attempt_exam_question (attempt_id, exam_question_id),
    INDEX idx_responses_attempt (attempt_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS proctor_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    attempt_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    details VARCHAR(255),
    occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_proctor_attempt FOREIGN KEY (attempt_id) REFERENCES exam_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_proctor_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_proctor_attempt_time (attempt_id, occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
