-- NQT MASTER - Phase 6: AI Generation Logs, Validation Results, Cached Explanations & System Settings

CREATE TABLE IF NOT EXISTS system_settings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    setting_key VARCHAR(100) NOT NULL UNIQUE,
    setting_value VARCHAR(500) NOT NULL,
    description VARCHAR(255),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS question_generation_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    requested_by BIGINT NULL,
    provider_name VARCHAR(60) NOT NULL,
    section VARCHAR(40) NOT NULL,
    topic VARCHAR(120) NOT NULL,
    difficulty VARCHAR(20) NOT NULL,
    source_type VARCHAR(40) NOT NULL,
    requested_count INT NOT NULL,
    generated_count INT NOT NULL DEFAULT 0,
    approved_count INT NOT NULL DEFAULT 0,
    rejected_count INT NOT NULL DEFAULT 0,
    api_calls_used INT NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL,
    error_message VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_qgl_user FOREIGN KEY (requested_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_qgl_created (created_at),
    INDEX idx_qgl_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS question_validation_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    question_id BIGINT NULL,
    generation_log_id BIGINT NULL,
    question_text_preview VARCHAR(300) NOT NULL,
    passed BOOLEAN NOT NULL,
    schema_valid BOOLEAN NOT NULL,
    fields_complete BOOLEAN NOT NULL,
    unique_options BOOLEAN NOT NULL,
    not_duplicate BOOLEAN NOT NULL,
    syllabus_relevant BOOLEAN NOT NULL,
    difficulty_valid BOOLEAN NOT NULL,
    ambiguity_check_passed BOOLEAN NOT NULL,
    independent_solver_matched BOOLEAN NOT NULL,
    deterministic_verified BOOLEAN NOT NULL DEFAULT FALSE,
    rejection_reason VARCHAR(500),
    validated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_qvr_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE,
    CONSTRAINT fk_qvr_log FOREIGN KEY (generation_log_id) REFERENCES question_generation_logs (id) ON DELETE SET NULL,
    INDEX idx_qvr_passed_time (passed, validated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ai_explanations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    question_id BIGINT NOT NULL UNIQUE,
    explanation_text TEXT NOT NULL,
    solution_steps TEXT,
    short_trick VARCHAR(500),
    alternative_approach TEXT,
    provider_name VARCHAR(60) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ai_exp_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO system_settings (setting_key, setting_value, description)
VALUES
    ('min_questions_per_section_difficulty', '10', 'Minimum approved questions per section & difficulty before triggering background refill'),
    ('daily_gemini_request_limit', '100', 'Maximum Gemini API calls allowed per UTC day'),
    ('background_generation_enabled', 'false', 'Enable scheduled background question pool refill when Gemini is enabled'),
    ('gemini_requests_today', '0', 'Counter for Gemini API calls made today'),
    ('gemini_quota_date', '2026-01-01', 'UTC date for daily Gemini quota reset')
ON DUPLICATE KEY UPDATE description = VALUES(description);
