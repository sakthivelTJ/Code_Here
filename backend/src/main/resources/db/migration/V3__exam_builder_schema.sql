-- NQT MASTER - Phase 3: Configurable Exam Packs, Attempts, Shuffled Questions & Exposure History

CREATE TABLE IF NOT EXISTS exams (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(60) NOT NULL UNIQUE,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(500),
    exam_mode VARCHAR(30) NOT NULL DEFAULT 'REAL_EXAM',
    total_duration_minutes INT NOT NULL,
    is_practice_model BOOLEAN NOT NULL DEFAULT TRUE,
    section_navigation_locked BOOLEAN NOT NULL DEFAULT TRUE,
    shuffle_options BOOLEAN NOT NULL DEFAULT TRUE,
    negative_marking_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_exams_code (code),
    INDEX idx_exams_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exam_sections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    exam_id BIGINT NOT NULL,
    section_type VARCHAR(40) NOT NULL,
    title VARCHAR(140) NOT NULL,
    section_order INT NOT NULL,
    question_count INT NOT NULL,
    duration_minutes INT NOT NULL,
    marks_per_question DECIMAL(5,2) NOT NULL DEFAULT 1.00,
    negative_marks_per_question DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT fk_exam_sections_exam FOREIGN KEY (exam_id) REFERENCES exams (id) ON DELETE CASCADE,
    INDEX idx_exam_sections_exam_order (exam_id, section_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exam_attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    exam_id BIGINT NOT NULL,
    exam_mode VARCHAR(30) NOT NULL,
    difficulty_mode VARCHAR(20) NOT NULL DEFAULT 'MIXED',
    easy_pct INT NOT NULL DEFAULT 20,
    medium_pct INT NOT NULL DEFAULT 40,
    hard_pct INT NOT NULL DEFAULT 30,
    expert_pct INT NOT NULL DEFAULT 10,
    random_seed BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'GENERATED',
    total_questions INT NOT NULL DEFAULT 0,
    total_marks DECIMAL(7,2) NOT NULL DEFAULT 0.00,
    score DECIMAL(7,2) NOT NULL DEFAULT 0.00,
    accuracy_pct DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    started_at TIMESTAMP NULL,
    expires_at TIMESTAMP NULL,
    submitted_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_attempts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_attempts_exam FOREIGN KEY (exam_id) REFERENCES exams (id),
    INDEX idx_attempts_user_created (user_id, created_at),
    INDEX idx_attempts_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exam_questions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    attempt_id BIGINT NOT NULL,
    exam_section_id BIGINT NULL,
    question_id BIGINT NOT NULL,
    section_type VARCHAR(40) NOT NULL,
    question_order INT NOT NULL,
    shuffled_options_json TEXT NOT NULL,
    correct_option_id BIGINT NULL,
    marks DECIMAL(5,2) NOT NULL DEFAULT 1.00,
    negative_marks DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT fk_exam_questions_attempt FOREIGN KEY (attempt_id) REFERENCES exam_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_exam_questions_section FOREIGN KEY (exam_section_id) REFERENCES exam_sections (id) ON DELETE SET NULL,
    CONSTRAINT fk_exam_questions_question FOREIGN KEY (question_id) REFERENCES questions (id),
    UNIQUE KEY uk_attempt_question (attempt_id, question_id),
    INDEX idx_exam_questions_attempt_order (attempt_id, question_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_question_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    attempt_id BIGINT NOT NULL,
    seen_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_uqh_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_uqh_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE,
    CONSTRAINT fk_uqh_attempt FOREIGN KEY (attempt_id) REFERENCES exam_attempts (id) ON DELETE CASCADE,
    INDEX idx_uqh_user_seen (user_id, seen_at),
    INDEX idx_uqh_user_question (user_id, question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS question_exposure_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    question_id BIGINT NOT NULL,
    attempt_id BIGINT NOT NULL,
    exposed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_qeh_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE,
    CONSTRAINT fk_qeh_attempt FOREIGN KEY (attempt_id) REFERENCES exam_attempts (id) ON DELETE CASCADE,
    INDEX idx_qeh_question_exposed (question_id, exposed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed Configurable Practice Exam Packs
INSERT INTO exams (code, title, description, exam_mode, total_duration_minutes, is_practice_model, section_navigation_locked, shuffle_options, negative_marking_enabled)
VALUES
    ('FULL_TCS_NQT', 'Full TCS NQT Mock (Practice Model)', 'Complete configurable simulation with Part A Foundation (75m) and Part B Advanced (115m). Not an official TCS hiring specification.', 'REAL_EXAM', 190, TRUE, TRUE, TRUE, FALSE),
    ('FOUNDATION_MOCK', 'Foundation Mock (Part A)', 'Numerical Ability, Verbal Ability, and Reasoning Ability under strict 75-minute timing.', 'REAL_EXAM', 75, TRUE, TRUE, TRUE, FALSE),
    ('ADVANCED_APTITUDE', 'Advanced Aptitude Mock (Part B)', 'Multi-step quantitative and complex reasoning drills in 25 minutes.', 'REAL_EXAM', 25, TRUE, TRUE, TRUE, FALSE),
    ('ADVANCED_CODING', 'Advanced Coding Mock (Part B)', 'Two algorithmic coding problems in 90 minutes (Sandbox unlocks in Phase 6).', 'REAL_EXAM', 90, TRUE, FALSE, FALSE, FALSE),
    ('QUICK_MOCK', 'Quick Mock (15 Questions)', 'Fast timed aptitude sprint with configurable difficulty mix.', 'REAL_EXAM', 20, TRUE, FALSE, TRUE, FALSE),
    ('TOPIC_PRACTICE', 'Topic-Wise Practice', 'Untimed mastery practice focused on a single syllabus topic with explanations.', 'PRACTICE', 0, TRUE, FALSE, TRUE, FALSE),
    ('PRIME_CHALLENGE', 'Prime Challenge Profile', 'High-complexity Hard & Expert preparation profile (not a guaranteed hiring cutoff).', 'REAL_EXAM', 60, TRUE, TRUE, TRUE, FALSE),
    ('DIGITAL_CHALLENGE', 'Digital Challenge Profile', 'Balanced Medium & Hard preparation profile for multi-step accuracy.', 'REAL_EXAM', 60, TRUE, TRUE, TRUE, FALSE)
ON DUPLICATE KEY UPDATE title = VALUES(title), description = VALUES(description);

-- Sections for FULL_TCS_NQT
INSERT INTO exam_sections (exam_id, section_type, title, section_order, question_count, duration_minutes, marks_per_question, negative_marks_per_question)
SELECT e.id, s.sec, s.ttl, s.ord, s.cnt, s.dur, 1.00, 0.00
FROM exams e
JOIN (
    SELECT 'NUMERICAL' AS sec, 'Part A: Numerical Ability' AS ttl, 1 AS ord, 20 AS cnt, 25 AS dur
    UNION ALL SELECT 'VERBAL', 'Part A: Verbal Ability', 2, 25, 25
    UNION ALL SELECT 'REASONING', 'Part A: Reasoning Ability', 3, 20, 25
    UNION ALL SELECT 'ADVANCED_APTITUDE', 'Part B: Advanced Quantitative & Reasoning', 4, 15, 25
    UNION ALL SELECT 'CODING', 'Part B: Advanced Coding', 5, 2, 90
) s
WHERE e.code = 'FULL_TCS_NQT'
  AND NOT EXISTS (SELECT 1 FROM exam_sections es WHERE es.exam_id = e.id);

-- Sections for FOUNDATION_MOCK
INSERT INTO exam_sections (exam_id, section_type, title, section_order, question_count, duration_minutes, marks_per_question, negative_marks_per_question)
SELECT e.id, s.sec, s.ttl, s.ord, s.cnt, s.dur, 1.00, 0.00
FROM exams e
JOIN (
    SELECT 'NUMERICAL' AS sec, 'Numerical Ability' AS ttl, 1 AS ord, 20 AS cnt, 25 AS dur
    UNION ALL SELECT 'VERBAL', 'Verbal Ability', 2, 25, 25
    UNION ALL SELECT 'REASONING', 'Reasoning Ability', 3, 20, 25
) s
WHERE e.code = 'FOUNDATION_MOCK'
  AND NOT EXISTS (SELECT 1 FROM exam_sections es WHERE es.exam_id = e.id);

-- Sections for ADVANCED_APTITUDE
INSERT INTO exam_sections (exam_id, section_type, title, section_order, question_count, duration_minutes, marks_per_question, negative_marks_per_question)
SELECT e.id, 'ADVANCED_APTITUDE', 'Advanced Quantitative & Reasoning', 1, 15, 25, 2.00, 0.00
FROM exams e
WHERE e.code = 'ADVANCED_APTITUDE'
  AND NOT EXISTS (SELECT 1 FROM exam_sections es WHERE es.exam_id = e.id);

-- Sections for ADVANCED_CODING
INSERT INTO exam_sections (exam_id, section_type, title, section_order, question_count, duration_minutes, marks_per_question, negative_marks_per_question)
SELECT e.id, 'CODING', 'Advanced Coding Challenges', 1, 2, 90, 25.00, 0.00
FROM exams e
WHERE e.code = 'ADVANCED_CODING'
  AND NOT EXISTS (SELECT 1 FROM exam_sections es WHERE es.exam_id = e.id);

-- Sections for QUICK_MOCK
INSERT INTO exam_sections (exam_id, section_type, title, section_order, question_count, duration_minutes, marks_per_question, negative_marks_per_question)
SELECT e.id, s.sec, s.ttl, s.ord, s.cnt, s.dur, 1.00, 0.00
FROM exams e
JOIN (
    SELECT 'NUMERICAL' AS sec, 'Quick Numerical Sprint' AS ttl, 1 AS ord, 6 AS cnt, 8 AS dur
    UNION ALL SELECT 'REASONING', 'Quick Reasoning Sprint', 2, 5, 7
    UNION ALL SELECT 'VERBAL', 'Quick Verbal Sprint', 3, 4, 5
) s
WHERE e.code = 'QUICK_MOCK'
  AND NOT EXISTS (SELECT 1 FROM exam_sections es WHERE es.exam_id = e.id);

-- Sections for TOPIC_PRACTICE
INSERT INTO exam_sections (exam_id, section_type, title, section_order, question_count, duration_minutes, marks_per_question, negative_marks_per_question)
SELECT e.id, 'NUMERICAL', 'Topic Practice Drill', 1, 10, 0, 1.00, 0.00
FROM exams e
WHERE e.code = 'TOPIC_PRACTICE'
  AND NOT EXISTS (SELECT 1 FROM exam_sections es WHERE es.exam_id = e.id);

-- Sections for PRIME_CHALLENGE
INSERT INTO exam_sections (exam_id, section_type, title, section_order, question_count, duration_minutes, marks_per_question, negative_marks_per_question)
SELECT e.id, s.sec, s.ttl, s.ord, s.cnt, s.dur, 2.00, 0.00
FROM exams e
JOIN (
    SELECT 'ADVANCED_APTITUDE' AS sec, 'Prime Quantitative & Logic' AS ttl, 1 AS ord, 15 AS cnt, 30 AS dur
    UNION ALL SELECT 'NUMERICAL', 'High-Complexity Numerical', 2, 10, 30
) s
WHERE e.code = 'PRIME_CHALLENGE'
  AND NOT EXISTS (SELECT 1 FROM exam_sections es WHERE es.exam_id = e.id);

-- Sections for DIGITAL_CHALLENGE
INSERT INTO exam_sections (exam_id, section_type, title, section_order, question_count, duration_minutes, marks_per_question, negative_marks_per_question)
SELECT e.id, s.sec, s.ttl, s.ord, s.cnt, s.dur, 1.50, 0.00
FROM exams e
JOIN (
    SELECT 'NUMERICAL' AS sec, 'Digital Numerical Ability' AS ttl, 1 AS ord, 12 AS cnt, 25 AS dur
    UNION ALL SELECT 'REASONING', 'Digital Reasoning', 2, 10, 20
    UNION ALL SELECT 'ADVANCED_APTITUDE', 'Digital Advanced Quant', 3, 8, 15
) s
WHERE e.code = 'DIGITAL_CHALLENGE'
  AND NOT EXISTS (SELECT 1 FROM exam_sections es WHERE es.exam_id = e.id);
