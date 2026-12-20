-- NQT MASTER - Phase 5: Coding Problems, Test Cases (Sample + Hidden), Submissions & Evaluation Results

CREATE TABLE IF NOT EXISTS coding_problems (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    question_id BIGINT NOT NULL UNIQUE,
    slug VARCHAR(120) NOT NULL UNIQUE,
    title VARCHAR(180) NOT NULL,
    input_format TEXT NOT NULL,
    output_format TEXT NOT NULL,
    constraints_text TEXT NOT NULL,
    sample_explanation TEXT,
    time_limit_ms INT NOT NULL DEFAULT 2000,
    memory_limit_kb INT NOT NULL DEFAULT 262144,
    partial_scoring_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    starter_code_java TEXT NOT NULL,
    starter_code_python TEXT NOT NULL,
    starter_code_cpp TEXT NOT NULL,
    reference_solution_java TEXT,
    expected_complexity VARCHAR(120),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_coding_problem_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE,
    INDEX idx_coding_problems_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS coding_test_cases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    coding_problem_id BIGINT NOT NULL,
    input_data TEXT NOT NULL,
    expected_output TEXT NOT NULL,
    is_sample BOOLEAN NOT NULL DEFAULT FALSE,
    weight INT NOT NULL DEFAULT 1,
    display_order INT NOT NULL DEFAULT 1,
    edge_case_tag VARCHAR(80),
    CONSTRAINT fk_test_case_problem FOREIGN KEY (coding_problem_id) REFERENCES coding_problems (id) ON DELETE CASCADE,
    INDEX idx_test_cases_problem_sample (coding_problem_id, is_sample, display_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS coding_submissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    coding_problem_id BIGINT NOT NULL,
    attempt_id BIGINT NULL,
    language VARCHAR(30) NOT NULL,
    source_code MEDIUMTEXT NOT NULL,
    submission_mode VARCHAR(20) NOT NULL,
    verdict VARCHAR(40) NOT NULL,
    passed_cases INT NOT NULL DEFAULT 0,
    total_cases INT NOT NULL DEFAULT 0,
    score_awarded DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    max_score DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    max_runtime_ms INT NULL,
    max_memory_kb INT NULL,
    compile_output TEXT,
    feedback_summary TEXT,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_coding_sub_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_coding_sub_problem FOREIGN KEY (coding_problem_id) REFERENCES coding_problems (id) ON DELETE CASCADE,
    CONSTRAINT fk_coding_sub_attempt FOREIGN KEY (attempt_id) REFERENCES exam_attempts (id) ON DELETE SET NULL,
    INDEX idx_coding_sub_user_problem (user_id, coding_problem_id, submitted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS coding_test_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    submission_id BIGINT NOT NULL,
    test_case_id BIGINT NOT NULL,
    is_sample BOOLEAN NOT NULL,
    passed BOOLEAN NOT NULL,
    status_label VARCHAR(40) NOT NULL,
    runtime_ms INT NULL,
    memory_kb INT NULL,
    actual_output TEXT,
    error_message TEXT,
    CONSTRAINT fk_ctr_submission FOREIGN KEY (submission_id) REFERENCES coding_submissions (id) ON DELETE CASCADE,
    CONSTRAINT fk_ctr_test_case FOREIGN KEY (test_case_id) REFERENCES coding_test_cases (id) ON DELETE CASCADE,
    INDEX idx_ctr_submission (submission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed Problem 1: Pair Sum Count (EASY/MEDIUM - Arrays & Hashing)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, expected_time_seconds, marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='CODING' AND topic='Arrays & Two Pointers' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='ADMIN_ADDED' LIMIT 1),
    'CODING', 'MEDIUM', 'CODING',
    'Given an integer array of size N and a target integer K, count the number of index pairs (i, j) with i < j such that arr[i] + arr[j] == K.',
    'Use a HashMap to store seen frequencies in O(N) time and O(N) space.',
    900, 25.00, 'APPROVED',
    SHA2('CODING|MEDIUM|pair-sum-count', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('CODING|MEDIUM|pair-sum-count', 256));

INSERT INTO coding_problems (
    question_id, slug, title, input_format, output_format, constraints_text, sample_explanation,
    time_limit_ms, memory_limit_kb, partial_scoring_enabled,
    starter_code_java, starter_code_python, starter_code_cpp, expected_complexity
)
SELECT
    q.id, 'pair-sum-count', 'Count Pairs With Target Sum',
    'First line contains two space-separated integers N and K.\nSecond line contains N space-separated integers.',
    'Print a single integer representing the count of valid pairs (i < j).',
    '1 <= N <= 100000\n-10^9 <= arr[i], K <= 10^9\nUse 64-bit integers for the count.',
    'For arr = [1, 5, 7, -1, 5] and K = 6, valid pairs are (1,5), (1,5), and (7,-1) -> total 3.',
    2000, 262144, TRUE,
    'import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        long k = sc.nextLong();\n        long[] arr = new long[n];\n        for (int i = 0; i < n; i++) arr[i] = sc.nextLong();\n        // Write your O(N) solution here\n    }\n}',
    'import sys\n\ndef solve():\n    data = sys.stdin.read().split()\n    if not data:\n        return\n    n = int(data[0])\n    k = int(data[1])\n    arr = list(map(int, data[2:2+n]))\n    # Write your O(N) solution here\n\nif __name__ == "__main__":\n    solve()',
    '#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n;\n    long long k;\n    cin >> n >> k;\n    vector<long long> arr(n);\n    for (int i = 0; i < n; i++) cin >> arr[i];\n    // Write your O(N) solution here\n    return 0;\n}',
    'O(N) time, O(N) space'
FROM questions q
WHERE q.content_hash = SHA2('CODING|MEDIUM|pair-sum-count', 256)
  AND NOT EXISTS (SELECT 1 FROM coding_problems cp WHERE cp.slug = 'pair-sum-count');

INSERT INTO coding_test_cases (coding_problem_id, input_data, expected_output, is_sample, weight, display_order, edge_case_tag)
SELECT cp.id, tc.inp, tc.outp, tc.samp, tc.wt, tc.ord, tc.tag
FROM coding_problems cp
JOIN (
    SELECT '5 6\n1 5 7 -1 5' AS inp, '3' AS outp, TRUE AS samp, 1 AS wt, 1 AS ord, 'SAMPLE_BASIC' AS tag
    UNION ALL SELECT '4 2\n1 1 1 1', '6', TRUE, 1, 2, 'DUPLICATES'
    UNION ALL SELECT '1 10\n10', '0', FALSE, 2, 3, 'BOUNDARY_SINGLE_ELEMENT'
    UNION ALL SELECT '6 0\n-3 3 -3 3 0 0', '5', FALSE, 2, 4, 'NEGATIVE_VALUES_AND_ZERO'
    UNION ALL SELECT '5 10\n2 4 6 8 12', '1', FALSE, 2, 5, 'STRICT_ORDER'
) tc
WHERE cp.slug = 'pair-sum-count'
  AND NOT EXISTS (SELECT 1 FROM coding_test_cases ctc WHERE ctc.coding_problem_id = cp.id);

-- Seed Problem 2: Longest Subarray Sum K (HARD - Prefix Sums & HashMap)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, expected_time_seconds, marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='CODING' AND topic='Sliding Window & Prefix Sums' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='ADMIN_ADDED' LIMIT 1),
    'CODING', 'HARD', 'CODING',
    'Given an integer array (which may contain negative, zero, and positive integers) of length N and an integer K, find the length of the longest contiguous subarray whose sum equals K.',
    'Track earliest index of each prefix sum in a HashMap so negative numbers are handled in O(N) time.',
    1200, 25.00, 'APPROVED',
    SHA2('CODING|HARD|longest-subarray-sum-k', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('CODING|HARD|longest-subarray-sum-k', 256));

INSERT INTO coding_problems (
    question_id, slug, title, input_format, output_format, constraints_text, sample_explanation,
    time_limit_ms, memory_limit_kb, partial_scoring_enabled,
    starter_code_java, starter_code_python, starter_code_cpp, expected_complexity
)
SELECT
    q.id, 'longest-subarray-sum-k', 'Longest Subarray With Sum K',
    'First line: N and K.\nSecond line: N space-separated integers.',
    'Print the maximum subarray length with sum K (0 if none exists).',
    '1 <= N <= 100000\n-10^5 <= arr[i] <= 10^5',
    'For [10, 5, 2, 7, 1, 9] and K = 15, [5, 2, 7, 1] has length 4.',
    2000, 262144, TRUE,
    'import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        long k = sc.nextLong();\n        long[] arr = new long[n];\n        for (int i = 0; i < n; i++) arr[i] = sc.nextLong();\n        // Write your prefix sum + HashMap solution here\n    }\n}',
    'import sys\n\ndef solve():\n    data = sys.stdin.read().split()\n    if not data:\n        return\n    n = int(data[0])\n    k = int(data[1])\n    arr = list(map(int, data[2:2+n]))\n    # Write your prefix sum + dict solution here\n\nif __name__ == "__main__":\n    solve()',
    '#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n;\n    long long k;\n    cin >> n >> k;\n    vector<long long> arr(n);\n    for (int i = 0; i < n; i++) cin >> arr[i];\n    // Write your prefix sum + unordered_map solution here\n    return 0;\n}',
    'O(N) time, O(N) space'
FROM questions q
WHERE q.content_hash = SHA2('CODING|HARD|longest-subarray-sum-k', 256)
  AND NOT EXISTS (SELECT 1 FROM coding_problems cp WHERE cp.slug = 'longest-subarray-sum-k');

INSERT INTO coding_test_cases (coding_problem_id, input_data, expected_output, is_sample, weight, display_order, edge_case_tag)
SELECT cp.id, tc.inp, tc.outp, tc.samp, tc.wt, tc.ord, tc.tag
FROM coding_problems cp
JOIN (
    SELECT '6 15\n10 5 2 7 1 9' AS inp, '4' AS outp, TRUE AS samp, 1 AS wt, 1 AS ord, 'SAMPLE_BASIC' AS tag
    UNION ALL SELECT '4 0\n-1 1 0 0', '4', TRUE, 1, 2, 'ZERO_AND_NEGATIVE'
    UNION ALL SELECT '5 100\n1 2 3 4 5', '0', FALSE, 2, 3, 'NO_VALID_SUBARRAY'
    UNION ALL SELECT '5 3\n-2 1 2 -1 3', '4', FALSE, 2, 4, 'NEGATIVE_PREFIX_REUSE'
) tc
WHERE cp.slug = 'longest-subarray-sum-k'
  AND NOT EXISTS (SELECT 1 FROM coding_test_cases ctc WHERE ctc.coding_problem_id = cp.id);
