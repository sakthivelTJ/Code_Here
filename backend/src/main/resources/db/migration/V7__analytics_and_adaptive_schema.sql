-- NQT MASTER - Phase 7: Performance Analytics, Topic Mastery & Adaptive Learning Profiles

CREATE TABLE IF NOT EXISTS performance_analytics (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    attempt_id BIGINT NOT NULL UNIQUE,
    score DECIMAL(7,2) NOT NULL DEFAULT 0.00,
    max_score DECIMAL(7,2) NOT NULL DEFAULT 0.00,
    accuracy_pct DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    attempted_count INT NOT NULL DEFAULT 0,
    skipped_count INT NOT NULL DEFAULT 0,
    avg_time_seconds DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pa_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_pa_attempt FOREIGN KEY (attempt_id) REFERENCES exam_attempts (id) ON DELETE CASCADE,
    INDEX idx_pa_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_topic_progress (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    section VARCHAR(40) NOT NULL,
    topic VARCHAR(120) NOT NULL,
    attempts_count INT NOT NULL DEFAULT 0,
    correct_count INT NOT NULL DEFAULT 0,
    total_time_seconds BIGINT NOT NULL DEFAULT 0,
    accuracy_pct DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    avg_time_seconds DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    mastery_level VARCHAR(20) NOT NULL DEFAULT 'BEGINNER',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_utp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    UNIQUE KEY uk_utp_user_sec_topic (user_id, section, topic),
    INDEX idx_utp_user_acc (user_id, accuracy_pct)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS adaptive_learning_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    section VARCHAR(40) NOT NULL,
    adaptive_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    current_difficulty VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    consecutive_high_accuracy INT NOT NULL DEFAULT 0,
    consecutive_low_accuracy INT NOT NULL DEFAULT 0,
    last_accuracy_pct DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    avg_solving_seconds INT NOT NULL DEFAULT 60,
    recommendation_note VARCHAR(500),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_alp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    UNIQUE KEY uk_alp_user_section (user_id, section)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
