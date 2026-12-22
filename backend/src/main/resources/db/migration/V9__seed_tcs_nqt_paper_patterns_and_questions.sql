-- NQT MASTER - Phase 9: Pattern-Verified Question Bank & Story-Wrapped Coding Seeds (Modeled on TCS NQT Paper 1-10 Blueprints)

-- Ensure extended categories exist across sections
INSERT INTO question_categories (section, topic, subtopic, description)
VALUES
    ('NUMERICAL', 'Statistics & Variation', 'Mean, Variance & Range', 'Mean shifts, wrong-entry corrections, and grouped range'),
    ('REASONING', 'Decision Making & Eligibility', 'Rule & Exception Trees', 'Multi-condition candidate screening and exception referrals'),
    ('ADVANCED_APTITUDE', 'Algebra, Quadratics & Inequalities', 'Vieta & Absolute Values', 'Quadratic roots, reciprocal identities, and nested modulus inequalities'),
    ('ADVANCED_APTITUDE', 'Coordinate Geometry & 3D Mensuration', 'Lines, Circles & Solids', 'Chord lengths, tangents, and inscribed 3D volumes')
ON DUPLICATE KEY UPDATE description = VALUES(description);

-- =====================================================================
-- SECTION 1: NUMERICAL ABILITY (7 Verified Pattern Questions)
-- =====================================================================

-- N1: Averages - Wrongly Recorded Score Correction
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='NUMERICAL' AND topic='Averages' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'NUMERICAL', 'EASY', 'MCQ',
    'The average score of 50 candidates in a mock test was initially calculated as 68. Later it was discovered that one candidate''s score was misread as 56 instead of the actual 65. What is the correct average score?',
    'Replacing 56 with 65 increases the total sum by 9 across 50 candidates, raising the mean by 9 / 50 = 0.18.',
    'Step 1: Net correction in total sum = 65 - 56 = +9.\nStep 2: Average correction = +9 / 50 = +0.18.\nStep 3: Correct average = 68 + 0.18 = 68.18.',
    'Correct Avg = Old Avg + (Actual - Misread) / N',
    45, 1.00, 0.00, 'APPROVED',
    SHA2('V9|NUMERICAL|EASY|wrong-score-average-50-68', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|NUMERICAL|EASY|wrong-score-average-50-68', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '67.82' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '68.18', TRUE, 2
    UNION ALL SELECT 'C', '68.25', FALSE, 3
    UNION ALL SELECT 'D', '68.45', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|NUMERICAL|EASY|wrong-score-average-50-68', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- N2: Averages - Last Person Exceeding Overall Mean
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='NUMERICAL' AND topic='Averages' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'NUMERICAL', 'MEDIUM', 'MCQ',
    'Nine friends visited a restaurant. Eight of them spent Rs 40 each on their meals, and the ninth person spent Rs 32 more than the average expenditure of all nine. What was the total money spent by all nine friends?',
    'Let the overall average be A. Then 9A = 8*40 + (A + 32), giving 8A = 352 and A = 44.',
    'Step 1: Let A be the overall average of all 9 friends.\nStep 2: Total spent = 9A = 320 + (A + 32) = A + 352.\nStep 3: 8A = 352 => A = Rs 44.\nStep 4: Total spent = 9 * 44 = Rs 396.',
    'Equate N * Avg to Known Sum + (Avg + Excess)',
    60, 1.00, 0.00, 'APPROVED',
    SHA2('V9|NUMERICAL|MEDIUM|nine-friends-meal-average', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|NUMERICAL|MEDIUM|nine-friends-meal-average', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, 'Rs 368' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', 'Rs 384', FALSE, 2
    UNION ALL SELECT 'C', 'Rs 396', TRUE, 3
    UNION ALL SELECT 'D', 'Rs 412', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|NUMERICAL|MEDIUM|nine-friends-meal-average', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- N3: Compound Interest - Equal Interval Geometric Growth
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='NUMERICAL' AND topic='Simple & Compound Interest' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'NUMERICAL', 'MEDIUM', 'MCQ',
    'A sum of money invested at compound interest (compounded annually) grows to Rs 4,500 after 4 years and to Rs 7,500 after 8 years at the same annual rate. What was the initial principal invested?',
    'Under annual compounding, equal time intervals multiply the amount by the same factor. Thus P / A4 = A4 / A8.',
    'Step 1: Over the 4-year block from year 4 to year 8, growth factor = 7500 / 4500 = 5 / 3.\nStep 2: Over the first 4 years, P * (5 / 3) = 4500.\nStep 3: P = 4500 * 3 / 5 = Rs 2,700.',
    'P = (A_T)^2 / A_(2T)',
    55, 1.00, 0.00, 'APPROVED',
    SHA2('V9|NUMERICAL|MEDIUM|ci-gp-4yr-8yr-2700', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|NUMERICAL|MEDIUM|ci-gp-4yr-8yr-2700', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, 'Rs 2,500' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', 'Rs 2,700', TRUE, 2
    UNION ALL SELECT 'C', 'Rs 3,000', FALSE, 3
    UNION ALL SELECT 'D', 'Rs 2,250', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|NUMERICAL|MEDIUM|ci-gp-4yr-8yr-2700', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- N4: Profit & Loss / Ratio - Dishonest Weight Manipulation
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='NUMERICAL' AND topic='Profit & Loss' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'NUMERICAL', 'MEDIUM', 'MCQ',
    'A trader claims to sell pulses at cost price, but manages to obtain 20% extra quantity from his supplier while buying, and gives 20% less weight than marked while selling. What is his overall profit percentage?',
    'Buying 1.2 units for the price of 1 and selling 0.8 units as 1 yields an effective ratio of 1.2 / 0.8 = 1.5, or 50% profit.',
    'Step 1: Let cost of 1000 g paid = Rs 1000; trader actually receives 1200 g (Rs 1000/1200 per g).\nStep 2: When selling nominal 1000 g for Rs 1000, trader parts with only 800 g.\nStep 3: Actual CP of 800 g = 800 * (1000/1200) = Rs 2000/3.\nStep 4: Profit % = ((1000 - 2000/3) / (2000/3)) * 100 = 50%.',
    'Profit Factor = (Received Qty Factor) / (Delivered Qty Factor)',
    60, 1.00, 0.00, 'APPROVED',
    SHA2('V9|NUMERICAL|MEDIUM|dishonest-trader-20-buy-20-sell', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|NUMERICAL|MEDIUM|dishonest-trader-20-buy-20-sell', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '40%' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '44%', FALSE, 2
    UNION ALL SELECT 'C', '50%', TRUE, 3
    UNION ALL SELECT 'D', '55%', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|NUMERICAL|MEDIUM|dishonest-trader-20-buy-20-sell', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- N5: Speed & Distance - Hourly Arithmetic Progression Speed
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='NUMERICAL' AND topic='Speed, Distance & Time' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'NUMERICAL', 'EASY', 'MCQ',
    'A delivery van starts at 42 km/h and increases its speed by 3 km/h at the end of every hour. What total distance does it cover in 12 hours?',
    'Distances covered in successive hours form an arithmetic progression with a = 42, d = 3, and n = 12.',
    'Step 1: Distance per hour: 42, 45, 48, ... (12 terms).\nStep 2: Sum S_12 = (12 / 2) * [2 * 42 + (12 - 1) * 3].\nStep 3: S_12 = 6 * [84 + 33] = 6 * 117 = 702 km.',
    'S_n = (n / 2) * [2a + (n - 1)d]',
    50, 1.00, 0.00, 'APPROVED',
    SHA2('V9|NUMERICAL|EASY|ap-speed-42-plus-3-12hrs', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|NUMERICAL|EASY|ap-speed-42-plus-3-12hrs', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '684 km' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '702 km', TRUE, 2
    UNION ALL SELECT 'C', '720 km', FALSE, 3
    UNION ALL SELECT 'D', '696 km', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|NUMERICAL|EASY|ap-speed-42-plus-3-12hrs', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- N6: Time & Work - Overlapping Work Fractions & Wage Sharing
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='NUMERICAL' AND topic='Time & Work' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'NUMERICAL', 'MEDIUM', 'MCQ',
    'Workers A, B, and C are contracted to finish a task for Rs 690. Together, A and B complete 17/23 of the work, while B and C together complete 9/23 of the work. If wages are divided in proportion to work done, how much does B receive?',
    'Adding (A + B) and (B + C) counts B twice relative to total work 1, so B = 17/23 + 9/23 - 1 = 3/23.',
    'Step 1: Work(A + B) + Work(B + C) = 17/23 + 9/23 = 26/23.\nStep 2: Work(A + B + C) = 1 = 23/23.\nStep 3: Work(B) = 26/23 - 23/23 = 3/23.\nStep 4: B''s wage = (3/23) * 690 = Rs 90.',
    'Share(B) = [Work(A+B) + Work(B+C) - 1] * Total Wage',
    55, 1.00, 0.00, 'APPROVED',
    SHA2('V9|NUMERICAL|MEDIUM|work-wages-690-b-share', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|NUMERICAL|MEDIUM|work-wages-690-b-share', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, 'Rs 60' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', 'Rs 90', TRUE, 2
    UNION ALL SELECT 'C', 'Rs 120', FALSE, 3
    UNION ALL SELECT 'D', 'Rs 150', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|NUMERICAL|MEDIUM|work-wages-690-b-share', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- N7: HCF & LCM - Minimum Square Tiles on Rectangular Wall
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='NUMERICAL' AND topic='LCM & HCF' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'NUMERICAL', 'MEDIUM', 'MCQ',
    'A rectangular wall measuring 10.73 m by 6.67 m is to be paved completely with identical square tiles of the largest possible size without cutting any tile. How many tiles are needed?',
    'Convert dimensions to centimeters (1073 cm and 667 cm), take HCF(1073, 667) = 29 cm as tile side, then multiply tile counts along length and width.',
    'Step 1: Length = 1073 cm, Breadth = 667 cm.\nStep 2: Euclidean HCF(1073, 667) = HCF(667, 406) = HCF(406, 261) = HCF(261, 145) = HCF(145, 116) = HCF(116, 29) = 29 cm.\nStep 3: Tiles count = (1073 / 29) * (667 / 29) = 37 * 23 = 851.',
    'Min Square Tiles = (L / HCF(L, B)) * (B / HCF(L, B))',
    70, 1.00, 0.00, 'APPROVED',
    SHA2('V9|NUMERICAL|MEDIUM|square-tiles-1073-667', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|NUMERICAL|MEDIUM|square-tiles-1073-667', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '791' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '851', TRUE, 2
    UNION ALL SELECT 'C', '899', FALSE, 3
    UNION ALL SELECT 'D', '923', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|NUMERICAL|MEDIUM|square-tiles-1073-667', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- =====================================================================
-- SECTION 2: VERBAL ABILITY (5 Verified Pattern Questions)
-- =====================================================================

-- V1: 4-Segment Error Spotting (Proximity Subject-Verb Agreement)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='VERBAL' AND topic='Grammar & Error Spotting' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'VERBAL', 'MEDIUM', 'MCQ',
    'Identify the segment that contains a grammatical error:\n(A) The rising cost of raw materials / (B) combined with tight supply schedules / (C) have forced smaller vendors / (D) to revise their annual budgets.',
    'The head noun of the subject is singular ("The rising cost"). Parenthetical phrases like "combined with ..." do not alter singular agreement.',
    'Step 1: Locate subject head noun -> "cost" (singular).\nStep 2: Ignore intervening prepositional/participial phrase "combined with tight supply schedules".\nStep 3: Segment (C) uses plural auxiliary "have forced" instead of singular "has forced".',
    'Singular Head Noun + "combined with / along with" -> Singular Verb',
    45, 1.00, 0.00, 'APPROVED',
    SHA2('V9|VERBAL|MEDIUM|error-spot-rising-cost-have-forced', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|VERBAL|MEDIUM|error-spot-rising-cost-have-forced', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '(A) The rising cost of raw materials' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '(B) combined with tight supply schedules', FALSE, 2
    UNION ALL SELECT 'C', '(C) have forced smaller vendors', TRUE, 3
    UNION ALL SELECT 'D', '(D) to revise their annual budgets.', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|VERBAL|MEDIUM|error-spot-rising-cost-have-forced', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- V2: Phrase Replacement (Prepositional Idiom)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='VERBAL' AND topic='Sentence Correction' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'VERBAL', 'EASY', 'MCQ',
    'Select the best replacement for the bracketed phrase:\nImproving digital literacy across rural schools [is the need for the hour] if we want inclusive economic growth.',
    'The standard English idiom is "the need of the hour", whereas "need for the hour" is unidiomatic.',
    'Step 1: Subject is the gerund phrase "Improving digital literacy" -> singular verb "is".\nStep 2: Fix idiom preposition from "for" to "of" -> "is the need of the hour".',
    'Standard Collocation: "need of the hour"',
    40, 1.00, 0.00, 'APPROVED',
    SHA2('V9|VERBAL|EASY|phrase-replace-need-of-the-hour', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|VERBAL|EASY|phrase-replace-need-of-the-hour', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, 'is the need of the hour' AS txt, TRUE AS corr, 1 AS ord
    UNION ALL SELECT 'B', 'are the need for the hour', FALSE, 2
    UNION ALL SELECT 'C', 'was needing of the hour', FALSE, 3
    UNION ALL SELECT 'D', 'No improvement required', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|VERBAL|EASY|phrase-replace-need-of-the-hour', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- V3: 4-Blank Contextual Idiom Sequence (Signature TCS NQT 4-Digit Mapping Format)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='VERBAL' AND topic='Sentence Completion' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'VERBAL', 'MEDIUM', 'MCQ',
    'Choose the correct 4-digit sequence matching the four numbered idioms to blanks (1), (2), (3), and (4):\nAfter delaying the product launch twice, the engineering lead (1) ______ and rebuilt the telemetry module (2) ______. Her new architecture (3) ______ for low-latency streaming, helping the team keep their (4) ______ ahead of the client audit.\nIdioms: 1. from scratch | 2. fits the bill | 3. made up her mind | 4. nose to the grindstone',
    'Blank (1) requires deciding ("made up her mind" = 3), (2) rebuilding anew ("from scratch" = 1), (3) meeting requirements ("fits the bill" = 2), and (4) sustained hard work ("nose to the grindstone" = 4).',
    'Step 1: (1) -> 3 ("made up her mind").\nStep 2: (2) -> 1 ("from scratch").\nStep 3: (3) -> 2 ("fits the bill").\nStep 4: (4) -> 4 ("nose to the grindstone").\nSequence = 3124.',
    'Match tense, preposition cues ("rebuilt ___"), and pronoun anchors across blanks',
    55, 1.00, 0.00, 'APPROVED',
    SHA2('V9|VERBAL|MEDIUM|4-blank-idiom-sequence-3124', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|VERBAL|MEDIUM|4-blank-idiom-sequence-3124', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '3124' AS txt, TRUE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '3214', FALSE, 2
    UNION ALL SELECT 'C', '1324', FALSE, 3
    UNION ALL SELECT 'D', '4123', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|VERBAL|MEDIUM|4-blank-idiom-sequence-3124', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- V4: S1-S4 Missing Middle Sentences (Para-Jumble)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='VERBAL' AND topic='Sentence Arrangement' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'VERBAL', 'MEDIUM', 'MCQ',
    'Sentences S1 and S4 are the fixed first and fourth sentences of a paragraph. Choose the option that gives the logically coherent middle pair (S2 and S3) from P, Q, and R.\nS1: Urban planners are increasingly replacing concrete storm drains with permeable bioswales.\nP: Additionally, deep-rooted native grasses filter runoff oils naturally before water enters aquifers.\nQ: Unlike smooth concrete channels, vegetated trenches slow peak rainwater surges during cloudbursts.\nR: Concrete curbs still remain cheaper to pour on steep mountain highways.\nS4: Consequently, several coastal cities now mandate bioswale strips along every new boulevard.',
    'Q immediately links S1''s concrete-vs-bioswale contrast, and P adds a second ecological benefit ("Additionally..."), bridging directly to S4''s policy conclusion.',
    'Step 1: S1 contrasts concrete drains and bioswales; Q follows naturally ("Unlike smooth concrete channels...").\nStep 2: P builds on Q with a second advantage introduced by "Additionally".\nStep 3: S4 closes with "Consequently...". Sequence = QP.',
    'Anchor S1 contrast -> Q, additive link -> P, policy outcome -> S4',
    60, 1.00, 0.00, 'APPROVED',
    SHA2('V9|VERBAL|MEDIUM|s1-s4-bioswales-qp', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|VERBAL|MEDIUM|s1-s4-bioswales-qp', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, 'PQ' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', 'QP', TRUE, 2
    UNION ALL SELECT 'C', 'QR', FALSE, 3
    UNION ALL SELECT 'D', 'RP', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|VERBAL|MEDIUM|s1-s4-bioswales-qp', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- V5: Reading Comprehension Inference
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='VERBAL' AND topic='Reading Comprehension' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'VERBAL', 'MEDIUM', 'MCQ',
    'Read the passage and answer: "Modern micro-grid controllers balance rooftop solar arrays with battery banks by predicting cloud cover five minutes ahead using sky-facing cameras. While diesel backup generators take nearly three minutes to synchronize frequency, solid-state inverters respond in under forty milliseconds, preventing voltage sags on hospital wards even when irradiance drops sharply." Which statement is directly supported by the passage?',
    'Comparing "nearly three minutes" for diesel generators with "under forty milliseconds" for solid-state inverters directly supports that inverters react far faster to stabilize voltage.',
    'Step 1: Check each claim strictly against passage facts.\nStep 2: Inverters (<40 ms) vs diesel (~3 min) prevents voltage sags during sharp drops.\nStep 3: Eliminate unsupported exaggerations ("eliminate battery banks", "cameras generate current", reversed speeds).',
    'Verify numerical comparisons literally against passage statements',
    60, 1.00, 0.00, 'APPROVED',
    SHA2('V9|VERBAL|MEDIUM|rc-microgrid-inverter-speed', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|VERBAL|MEDIUM|rc-microgrid-inverter-speed', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, 'Solid-state inverters react substantially faster than diesel generators to protect voltage stability.' AS txt, TRUE AS corr, 1 AS ord
    UNION ALL SELECT 'B', 'Rooftop solar panels eliminate the need for battery banks during overcast weeks.', FALSE, 2
    UNION ALL SELECT 'C', 'Sky-facing cameras physically generate backup current during cloud cover.', FALSE, 3
    UNION ALL SELECT 'D', 'Hospital wards prefer diesel generators because they synchronize within forty milliseconds.', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|VERBAL|MEDIUM|rc-microgrid-inverter-speed', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- =====================================================================
-- SECTION 3: REASONING ABILITY (6 Verified Pattern Questions)
-- =====================================================================

-- R1: Letter-Cluster Odd-One-Out
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='REASONING' AND topic='Number & Letter Series' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'REASONING', 'EASY', 'MCQ',
    'Three of the following four letter clusters follow the same alphabetical position rule and thus form a group. Which cluster does NOT belong to that group?',
    'Converting to A=1..Z=26: DFIM (4,6,9,13), HJMQ (8,10,13,17), and PRUY (16,18,21,25) follow +2, +3, +4 increments, whereas KMQU (11,13,17,21) follows +2, +4, +4.',
    'Step 1: DFIM -> +2, +3, +4.\nStep 2: HJMQ -> +2, +3, +4.\nStep 3: PRUY -> +2, +3, +4.\nStep 4: KMQU -> K(11)->M(13)[+2]->Q(17)[+4]->U(21)[+4] -> odd one out.',
    'Convert letters to 1-26 numerical positions immediately',
    45, 1.00, 0.00, 'APPROVED',
    SHA2('V9|REASONING|EASY|odd-letter-cluster-kmqu', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|REASONING|EASY|odd-letter-cluster-kmqu', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, 'DFIM' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', 'HJMQ', FALSE, 2
    UNION ALL SELECT 'C', 'PRUY', FALSE, 3
    UNION ALL SELECT 'D', 'KMQU', TRUE, 4
) opts
WHERE q.content_hash = SHA2('V9|REASONING|EASY|odd-letter-cluster-kmqu', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- R2: Symbol-Coded Blood Relations
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='REASONING' AND topic='Blood Relations' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'REASONING', 'MEDIUM', 'MCQ',
    'Read the symbol rules carefully:\nA @ B means A is the mother of B.\nA + B means A is the brother of B.\nA $ B means A is the husband of B.\nA & B means A is the daughter of B.\nHow is T related to D in the expression: T + L & B $ K @ D?',
    'T is the brother of L; L is daughter of B; B is husband of K; K is mother of D. Hence T, L, and D are siblings with T male.',
    'Step 1: T + L => T is male and brother of L.\nStep 2: L & B => L is daughter of B, so T and L are children of B.\nStep 3: B $ K => B (husband) and K (wife) are parents of T and L.\nStep 4: K @ D => K is also mother of D.\nStep 5: Since T is male and shares parents B and K with D, T is D''s brother.',
    'Decode symbol chain pair-by-pair and tag each node gender',
    65, 1.00, 0.00, 'APPROVED',
    SHA2('V9|REASONING|MEDIUM|coded-blood-relation-t-brother-d', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|REASONING|MEDIUM|coded-blood-relation-t-brother-d', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, 'Father' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', 'Brother', TRUE, 2
    UNION ALL SELECT 'C', 'Uncle', FALSE, 3
    UNION ALL SELECT 'D', 'Nephew', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|REASONING|MEDIUM|coded-blood-relation-t-brother-d', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- R3: Coding-Decoding (Position+1 Cipher)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='REASONING' AND topic='Coding-Decoding' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'REASONING', 'EASY', 'MCQ',
    'In a certain code language, ''BOMB'' is written as ''316143'' and ''CARD'' is written as ''42195''. How will ''FLOW'' be written in that code language?',
    'Each letter is encoded as (alphabet position + 1) concatenated together.',
    'Step 1: Check BOMB -> B(2)+1=3, O(15)+1=16, M(13)+1=14, B(2)+1=3 -> 316143.\nStep 2: Check CARD -> C(3)+1=4, A(1)+1=2, R(18)+1=19, D(4)+1=5 -> 42195.\nStep 3: Encode FLOW -> F(6)+1=7, L(12)+1=13, O(15)+1=16, W(23)+1=24 -> 7131624.',
    'Test Alphabet Index +/- k against sample word code digits',
    45, 1.00, 0.00, 'APPROVED',
    SHA2('V9|REASONING|EASY|code-bomb-card-flow-7131624', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|REASONING|EASY|code-bomb-card-flow-7131624', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '6121523' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '7131624', TRUE, 2
    UNION ALL SELECT 'C', '7121624', FALSE, 3
    UNION ALL SELECT 'D', '7131523', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|REASONING|EASY|code-bomb-card-flow-7131624', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- R4: 3-Statement Data Sufficiency
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='REASONING' AND topic='Data Sufficiency' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'REASONING', 'MEDIUM', 'MCQ',
    'What is the exact value of the two-digit positive integer N?\nStatement I: The sum of the two digits of N is 9.\nStatement II: When the digits are reversed, the new number exceeds N by 27.\nStatement III: The tens digit is strictly smaller than the units digit.',
    'Statements I and II give a unique linear system (a + b = 9 and b - a = 3 => N = 36), whereas II and III alone leave multiple valid two-digit numbers.',
    'Step 1: Let N = 10a + b. Statement I alone gives multiple pairs (18, 27, 36, 45, ...).\nStep 2: Statement II alone gives 9(b - a) = 27 => b - a = 3 (14, 25, 36, 47, 58, 69).\nStep 3: Statement III (a < b) is already implied by II and adds no new constraint to I.\nStep 4: Combining I and II yields b = 6, a = 3 => N = 36 uniquely.',
    'Check each pair of statements for a unique solution before adding the 3rd',
    65, 1.00, 0.00, 'APPROVED',
    SHA2('V9|REASONING|MEDIUM|ds-3stmt-two-digit-36', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|REASONING|MEDIUM|ds-3stmt-two-digit-36', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, 'Statements I and III together are sufficient' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', 'Statements II and III together are sufficient', FALSE, 2
    UNION ALL SELECT 'C', 'Statements I and II together are sufficient', TRUE, 3
    UNION ALL SELECT 'D', 'All three statements together are required', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|REASONING|MEDIUM|ds-3stmt-two-digit-36', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- R5: Rule-Based Eligibility / Decision Making
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='REASONING' AND topic='Decision Making & Eligibility' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'REASONING', 'MEDIUM', 'MCQ',
    'A firm hires graduate trainees under these mandatory rules:\n(i) Minimum 65% in B.Tech;\n(ii) Minimum 70% in Class 12;\n(iii) Zero active backlogs;\n(iv) Age between 21 and 25 years on 01-Jan-2026.\nException: If only condition (ii) fails, refer to the HR Director provided the candidate scored 75% or more in B.Tech.\nCandidate Meera is 23 years old on 01-Jan-2026, has 0 backlogs, 78% in B.Tech, and 68% in Class 12. What is the decision?',
    'Meera satisfies (i), (iii), and (iv), fails only (ii) at 68%, and qualifies under the exception because her B.Tech score (78%) is >= 75%.',
    'Step 1: Check (i) B.Tech 78% >= 65% (Pass).\nStep 2: Check (ii) Class 12 68% < 70% (Fail).\nStep 3: Check (iii) 0 backlogs (Pass).\nStep 4: Check (iv) Age 23 in [21, 25] (Pass).\nStep 5: Apply exception for (ii): B.Tech 78% >= 75% => Referred to the HR Director.',
    'Verify all primary rules in a table, then check matching exception clauses',
    70, 1.00, 0.00, 'APPROVED',
    SHA2('V9|REASONING|MEDIUM|eligibility-meera-hr-director', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|REASONING|MEDIUM|eligibility-meera-hr-director', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, 'Selected directly' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', 'Rejected due to Class 12 marks', FALSE, 2
    UNION ALL SELECT 'C', 'Referred to the HR Director', TRUE, 3
    UNION ALL SELECT 'D', 'Data inadequate to decide', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|REASONING|MEDIUM|eligibility-meera-hr-director', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- R6: Word-to-Digit Positional Mapping
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='REASONING' AND topic='Coding-Decoding' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'REASONING', 'EASY', 'MCQ',
    'In a positional substitution code, ''TONE'' is coded as ''4285'', ''CARE'' is coded as ''1795'', and ''CONE'' is coded as ''1285''. What is the code for ''ACORN''?',
    'Comparing the aligned positions across TONE, CARE, and CONE gives A=7, C=1, O=2, R=9, N=8.',
    'Step 1: TONE=4285 => T=4, O=2, N=8, E=5.\nStep 2: CARE=1795 => C=1, A=7, R=9, E=5.\nStep 3: CONE=1285 confirms C=1, O=2, N=8, E=5.\nStep 4: ACORN -> 7 1 2 9 8 = 71298.',
    'Cross-check overlapping letters to confirm positional alignment',
    45, 1.00, 0.00, 'APPROVED',
    SHA2('V9|REASONING|EASY|word-digit-acorn-71298', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|REASONING|EASY|word-digit-acorn-71298', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '71298' AS txt, TRUE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '71928', FALSE, 2
    UNION ALL SELECT 'C', '72198', FALSE, 3
    UNION ALL SELECT 'D', '17298', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|REASONING|EASY|word-digit-acorn-71298', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- =====================================================================
-- SECTION 4: ADVANCED APTITUDE (6 Verified Pattern Questions)
-- =====================================================================

-- A1: Quadratic Roots & Vieta Identities
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='ADVANCED_APTITUDE' AND topic='Algebra, Quadratics & Inequalities' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'ADVANCED_APTITUDE', 'HARD', 'MCQ',
    'If alpha and beta are the roots of x^2 - 5x + 3 = 0, what is the value of (alpha^3 + beta^3) / (alpha^(-3) + beta^(-3))?',
    'Factoring out (alpha*beta)^3 simplifies the ratio directly to (alpha * beta)^3 = 3^3 = 27.',
    'Step 1: Sum of roots alpha + beta = 5; product alpha * beta = 3.\nStep 2: alpha^(-3) + beta^(-3) = (alpha^3 + beta^3) / (alpha * beta)^3.\nStep 3: Since alpha^3 + beta^3 = 5^3 - 3(3)(5) = 80 != 0, dividing yields (alpha * beta)^3 = 3^3 = 27.',
    'a^k + b^k divided by a^(-k) + b^(-k) equals (ab)^k when a^k + b^k != 0',
    75, 1.00, 0.00, 'APPROVED',
    SHA2('V9|ADVANCED_APTITUDE|HARD|vieta-alpha3-beta3-ratio-27', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|ADVANCED_APTITUDE|HARD|vieta-alpha3-beta3-ratio-27', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '9' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '27', TRUE, 2
    UNION ALL SELECT 'C', '45', FALSE, 3
    UNION ALL SELECT 'D', '80', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|ADVANCED_APTITUDE|HARD|vieta-alpha3-beta3-ratio-27', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- A2: Nested Absolute Value Equation
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='ADVANCED_APTITUDE' AND topic='Algebra, Quadratics & Inequalities' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'ADVANCED_APTITUDE', 'HARD', 'MCQ',
    'How many real values of x satisfy the equation |x - |x - 4|| = 6?',
    'For x >= 4, the expression collapses to |4| = 4 != 6. For x < 4, |2x - 4| = 6 gives x = 5 (invalid for x < 4) and x = -1 (valid), leaving 1 solution.',
    'Step 1: Case x >= 4: |x - (x - 4)| = |4| = 4 != 6 (0 solutions).\nStep 2: Case x < 4: |x - (4 - x)| = |2x - 4| = 6.\nStep 3: 2x - 4 = 6 gives x = 5 (rejected since 5 >= 4); 2x - 4 = -6 gives x = -1 (valid since -1 < 4).\nStep 4: Total real solutions = 1.',
    'Always validate candidate roots against each modulus branch domain',
    90, 1.00, 0.00, 'APPROVED',
    SHA2('V9|ADVANCED_APTITUDE|HARD|nested-abs-x-minus-abs-x-4-eq-6', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|ADVANCED_APTITUDE|HARD|nested-abs-x-minus-abs-x-4-eq-6', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '0' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '1', TRUE, 2
    UNION ALL SELECT 'C', '2', FALSE, 3
    UNION ALL SELECT 'D', '3', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|ADVANCED_APTITUDE|HARD|nested-abs-x-minus-abs-x-4-eq-6', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- A3: Independent Events Probability System
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='ADVANCED_APTITUDE' AND topic='Advanced Probability & P&C' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'ADVANCED_APTITUDE', 'MEDIUM', 'MCQ',
    'For two independent events A and B, the probability that both occur is 1/6 and the probability that neither occurs is 1/3. Which of the following can be P(A)?',
    'Using P(A)*P(B) = 1/6 and (1 - P(A))*(1 - P(B)) = 1/3 gives P(A) + P(B) = 5/6, whose quadratic roots are 1/2 and 1/3.',
    'Step 1: Let p = P(A) and q = P(B). pq = 1/6.\nStep 2: (1 - p)(1 - q) = 1 - (p + q) + pq = 1/3 => p + q = 1 + 1/6 - 1/3 = 5/6.\nStep 3: Solve 6t^2 - 5t + 1 = 0 => (2t - 1)(3t - 1) = 0 => t = 1/2 or 1/3.',
    'Form quadratic t^2 - (p + q)t + pq = 0 from independence equations',
    75, 1.00, 0.00, 'APPROVED',
    SHA2('V9|ADVANCED_APTITUDE|MEDIUM|indep-events-1-6-and-1-3', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|ADVANCED_APTITUDE|MEDIUM|indep-events-1-6-and-1-3', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '1/4' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '1/2', TRUE, 2
    UNION ALL SELECT 'C', '2/3', FALSE, 3
    UNION ALL SELECT 'D', '5/6', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|ADVANCED_APTITUDE|MEDIUM|indep-events-1-6-and-1-3', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- A4: Stopping Game Dice Probability (Sum 7 Before Sum 6)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='ADVANCED_APTITUDE' AND topic='Advanced Probability & P&C' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'ADVANCED_APTITUDE', 'MEDIUM', 'MCQ',
    'Two fair six-sided dice are rolled repeatedly until the sum of the upturned faces is either 6 or 7. What is the probability that a sum of 7 appears before a sum of 6?',
    'Sum 6 occurs in 5 ways and sum 7 in 6 ways; conditioning on the stopping rolls gives 6 / (6 + 5) = 6/11.',
    'Step 1: Outcomes for sum 6: (1,5),(2,4),(3,3),(4,2),(5,1) -> 5 ways.\nStep 2: Outcomes for sum 7: (1,6),(2,5),(3,4),(4,3),(5,2),(6,1) -> 6 ways.\nStep 3: Any other roll simply repeats the trial, so P(7 before 6) = 6 / (5 + 6) = 6/11.',
    'P(Event A before Event B) = P(A) / (P(A) + P(B))',
    65, 1.00, 0.00, 'APPROVED',
    SHA2('V9|ADVANCED_APTITUDE|MEDIUM|dice-sum-7-before-sum-6', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|ADVANCED_APTITUDE|MEDIUM|dice-sum-7-before-sum-6', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '1/2' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '6/11', TRUE, 2
    UNION ALL SELECT 'C', '5/11', FALSE, 3
    UNION ALL SELECT 'D', '7/13', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|ADVANCED_APTITUDE|MEDIUM|dice-sum-7-before-sum-6', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- A5: Coordinate Geometry - Chord Length Intercepted on Circle
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='ADVANCED_APTITUDE' AND topic='Coordinate Geometry & 3D Mensuration' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'ADVANCED_APTITUDE', 'MEDIUM', 'MCQ',
    'What is the length of the chord intercepted by the circle x^2 + y^2 = 25 on the straight line 3x + 4y = 15?',
    'The perpendicular distance from center (0, 0) to 3x + 4y - 15 = 0 is 3, and radius is 5, giving half-chord sqrt(5^2 - 3^2) = 4 and full chord 8.',
    'Step 1: Center = (0, 0), Radius R = 5.\nStep 2: Distance d = |0 + 0 - 15| / sqrt(3^2 + 4^2) = 15 / 5 = 3.\nStep 3: Half chord = sqrt(5^2 - 3^2) = 4.\nStep 4: Chord length = 2 * 4 = 8.',
    'Chord Length = 2 * sqrt(R^2 - d^2)',
    65, 1.00, 0.00, 'APPROVED',
    SHA2('V9|ADVANCED_APTITUDE|MEDIUM|circle-chord-25-3x4y15', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|ADVANCED_APTITUDE|MEDIUM|circle-chord-25-3x4y15', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '4' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '6', FALSE, 2
    UNION ALL SELECT 'C', '8', TRUE, 3
    UNION ALL SELECT 'D', '10', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|ADVANCED_APTITUDE|MEDIUM|circle-chord-25-3x4y15', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- A6: Multi-Row Boat Upstream/Downstream DI Synthesis
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, solution_steps, formula_hint,
    expected_time_seconds, marks, negative_marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='ADVANCED_APTITUDE' AND topic='Complex Puzzles & DI' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'ADVANCED_APTITUDE', 'HARD', 'MCQ',
    'On Thursday, a boat whose still-water speed is 12 km/h covers 32 km downstream in 2 hours. On Saturday, with the exact same river stream speed, the boat covers 60 km downstream and 36 km upstream in a total of 6 hours. What is the boat''s still-water speed on Saturday?',
    'Thursday gives stream speed u = 16 - 12 = 4 km/h. Solving 60/(v + 4) + 36/(v - 4) = 6 for v > 4 yields v = 16 km/h.',
    'Step 1: Thursday downstream speed = 32 / 2 = 16 km/h => stream speed u = 16 - 12 = 4 km/h.\nStep 2: Saturday equation: 60/(v + 4) + 36/(v - 4) = 6 => 10/(v + 4) + 6/(v - 4) = 1.\nStep 3: 10(v - 4) + 6(v + 4) = v^2 - 16 => 16v - 16 = v^2 - 16 => v = 16 km/h (v > 4).',
    'Downstream = v + u; Upstream = v - u',
    90, 1.00, 0.00, 'APPROVED',
    SHA2('V9|ADVANCED_APTITUDE|HARD|boat-stream-di-16kmh', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|ADVANCED_APTITUDE|HARD|boat-stream-di-16kmh', 256));

INSERT INTO question_options (question_id, option_label, option_text, is_correct, display_order)
SELECT q.id, opts.lbl, opts.txt, opts.corr, opts.ord
FROM questions q
JOIN (
    SELECT 'A' AS lbl, '14 km/h' AS txt, FALSE AS corr, 1 AS ord
    UNION ALL SELECT 'B', '16 km/h', TRUE, 2
    UNION ALL SELECT 'C', '18 km/h', FALSE, 3
    UNION ALL SELECT 'D', '20 km/h', FALSE, 4
) opts
WHERE q.content_hash = SHA2('V9|ADVANCED_APTITUDE|HARD|boat-stream-di-16kmh', 256)
  AND NOT EXISTS (SELECT 1 FROM question_options qo WHERE qo.question_id = q.id);

-- =====================================================================
-- SECTION 5: ADVANCED CODING (5 Story-Wrapped Pattern Challenges)
-- =====================================================================

-- C1: Golden House Coin Sequence (Sliding Window - Paper 5/6 Archetype)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, expected_time_seconds, marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='CODING' AND topic='Sliding Window & Prefix Sums' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='PATTERN_INSPIRED' LIMIT 1),
    'CODING', 'MEDIUM', 'CODING',
    'A traveler passes N numbered rooms in a row (1 to N), where room i contains coins[i] gold coins (positive integers). Find a contiguous range of rooms [L, R] whose coin sum equals K. If multiple ranges sum to K, return the one with the smallest starting index L. If no such range exists, print -1.',
    'Because all room coin values are positive, a two-pointer sliding window locates the earliest matching contiguous range in O(N) time and O(1) extra space.',
    900, 25.00, 'APPROVED',
    SHA2('V9|CODING|MEDIUM|golden-house-coin-sum', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|CODING|MEDIUM|golden-house-coin-sum', 256));

INSERT INTO coding_problems (
    question_id, slug, title, input_format, output_format, constraints_text, sample_explanation,
    time_limit_ms, memory_limit_kb, partial_scoring_enabled,
    starter_code_java, starter_code_python, starter_code_cpp, expected_complexity
)
SELECT
    q.id, 'golden-house-coin-sum', 'Golden House Coin Sequence',
    'First line contains two integers N and K.\nSecond line contains N space-separated positive integers coins[1..N].',
    'Print two space-separated integers L and R (1-based indices) for the earliest matching subarray, or -1 if none exists.',
    '1 <= N <= 100000\n1 <= coins[i] <= 10^9\n1 <= K <= 10^14\nUse 64-bit integers for the running sum and K.',
    'For N=10, K=15 and [5 3 7 14 18 1 18 4 8 3], rooms 1 to 3 sum to 5 + 3 + 7 = 15, so output is 1 3.',
    2000, 262144, TRUE,
    'import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        if (!sc.hasNextInt()) return;\n        int n = sc.nextInt();\n        long k = sc.nextLong();\n        long[] coins = new long[n];\n        for (int i = 0; i < n; i++) coins[i] = sc.nextLong();\n        // Write your sliding window solution here\n    }\n}',
    'import sys\n\ndef solve():\n    data = sys.stdin.read().split()\n    if not data:\n        return\n    n = int(data[0])\n    k = int(data[1])\n    coins = list(map(int, data[2:2+n]))\n    # Write your sliding window solution here\n\nif __name__ == "__main__":\n    solve()',
    '#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n;\n    long long k;\n    if (!(cin >> n >> k)) return 0;\n    vector<long long> coins(n);\n    for (int i = 0; i < n; i++) cin >> coins[i];\n    // Write your sliding window solution here\n    return 0;\n}',
    'O(N) time, O(1) auxiliary space'
FROM questions q
WHERE q.content_hash = SHA2('V9|CODING|MEDIUM|golden-house-coin-sum', 256)
  AND NOT EXISTS (SELECT 1 FROM coding_problems cp WHERE cp.slug = 'golden-house-coin-sum');

INSERT INTO coding_test_cases (coding_problem_id, input_data, expected_output, is_sample, weight, display_order, edge_case_tag)
SELECT cp.id, tc.inp, tc.outp, tc.samp, tc.wt, tc.ord, tc.tag
FROM coding_problems cp
JOIN (
    SELECT '10 15\n5 3 7 14 18 1 18 4 8 3' AS inp, '1 3' AS outp, TRUE AS samp, 1 AS wt, 1 AS ord, 'SAMPLE_BASIC' AS tag
    UNION ALL SELECT '6 12\n4 2 5 7 3 9', '3 4', TRUE, 1, 2, 'SAMPLE_MID_WINDOW'
    UNION ALL SELECT '5 20\n1 2 3 4 5', '-1', FALSE, 2, 3, 'NO_MATCH'
    UNION ALL SELECT '4 7\n8 9 7 2', '3 3', FALSE, 2, 4, 'SINGLE_ELEMENT_MATCH'
    UNION ALL SELECT '3 3000000000\n1000000000 2000000000 500000000', '1 2', FALSE, 2, 5, 'OVERFLOW_64BIT'
) tc
WHERE cp.slug = 'golden-house-coin-sum'
  AND NOT EXISTS (SELECT 1 FROM coding_test_cases ctc WHERE ctc.coding_problem_id = cp.id);

-- C2: Signal Character Filtering (Strings & Hashing - Paper 8 Archetype)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, expected_time_seconds, marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='CODING' AND topic='Strings & Hashing' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'CODING', 'EASY', 'CODING',
    'Given two lowercase strings A and B, remove from string A every character that occurs anywhere in string B while preserving the original relative order of the remaining characters. If no characters remain, print EMPTY.',
    'Record characters present in B using a 26-letter boolean lookup array, then filter characters from A in O(|A| + |B|) time.',
    600, 25.00, 'APPROVED',
    SHA2('V9|CODING|EASY|signal-filter-string', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|CODING|EASY|signal-filter-string', 256));

INSERT INTO coding_problems (
    question_id, slug, title, input_format, output_format, constraints_text, sample_explanation,
    time_limit_ms, memory_limit_kb, partial_scoring_enabled,
    starter_code_java, starter_code_python, starter_code_cpp, expected_complexity
)
SELECT
    q.id, 'signal-filter-string', 'Signal Character Filtering',
    'First line contains string A.\nSecond line contains string B.',
    'Print the filtered string, or EMPTY if every character in A was removed.',
    '1 <= |A|, |B| <= 100000\nStrings consist solely of lowercase English letters (a-z).',
    'Removing every ''t'' and ''i'' from "tiger" produces "ger".',
    2000, 262144, TRUE,
    'import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        if (!sc.hasNextLine()) return;\n        String a = sc.nextLine().trim();\n        String b = sc.hasNextLine() ? sc.nextLine().trim() : "";\n        // Write your character filtering solution here\n    }\n}',
    'import sys\n\ndef solve():\n    lines = sys.stdin.read().splitlines()\n    if not lines:\n        return\n    a = lines[0].strip()\n    b = lines[1].strip() if len(lines) > 1 else ""\n    # Write your character filtering solution here\n\nif __name__ == "__main__":\n    solve()',
    '#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    string a, b;\n    if (!getline(cin, a)) return 0;\n    getline(cin, b);\n    // Write your character filtering solution here\n    return 0;\n}',
    'O(|A| + |B|) time, O(1) alphabet space'
FROM questions q
WHERE q.content_hash = SHA2('V9|CODING|EASY|signal-filter-string', 256)
  AND NOT EXISTS (SELECT 1 FROM coding_problems cp WHERE cp.slug = 'signal-filter-string');

INSERT INTO coding_test_cases (coding_problem_id, input_data, expected_output, is_sample, weight, display_order, edge_case_tag)
SELECT cp.id, tc.inp, tc.outp, tc.samp, tc.wt, tc.ord, tc.tag
FROM coding_problems cp
JOIN (
    SELECT 'tiger\nti' AS inp, 'ger' AS outp, TRUE AS samp, 1 AS wt, 1 AS ord, 'SAMPLE_BASIC' AS tag
    UNION ALL SELECT 'occurrence\ncar', 'ouene', TRUE, 1, 2, 'SAMPLE_REPEATS'
    UNION ALL SELECT 'abab\nba', 'EMPTY', FALSE, 2, 3, 'ALL_FILTERED'
    UNION ALL SELECT 'hello\nxyz', 'hello', FALSE, 2, 4, 'DISJOINT_STRINGS'
    UNION ALL SELECT 'programming\ngm', 'prorain', FALSE, 2, 5, 'MULTIPLE_REMOVALS'
) tc
WHERE cp.slug = 'signal-filter-string'
  AND NOT EXISTS (SELECT 1 FROM coding_test_cases ctc WHERE ctc.coding_problem_id = cp.id);

-- C3: Strong Ground Union Median (Sorting & Binary Search - Paper 10 Archetype)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, expected_time_seconds, marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='CODING' AND topic='Sorting & Binary Search' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'CODING', 'MEDIUM', 'CODING',
    'Engineers merge two survey elevation arrays of lengths N1 and N2 to reinforce bridge piers. Combine both arrays, discard duplicate values so only unique elements remain, sort them in strictly ascending order, and compute the median. Print the median formatted to exactly one decimal place.',
    'Insert all elements into a sorted unique container (TreeSet / sorted set), then take the middle value (if odd count) or average of two middle values (if even count).',
    900, 25.00, 'APPROVED',
    SHA2('V9|CODING|MEDIUM|bridge-union-median', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|CODING|MEDIUM|bridge-union-median', 256));

INSERT INTO coding_problems (
    question_id, slug, title, input_format, output_format, constraints_text, sample_explanation,
    time_limit_ms, memory_limit_kb, partial_scoring_enabled,
    starter_code_java, starter_code_python, starter_code_cpp, expected_complexity
)
SELECT
    q.id, 'bridge-union-median', 'Strong Ground Union Median',
    'First line contains two integers N1 and N2.\nSecond line contains N1 space-separated integers.\nThird line contains N2 space-separated integers.',
    'Print the median of the sorted deduplicated union formatted to exactly 1 decimal place (for example 3.0 or 2.5).',
    '1 <= N1, N2 <= 100000\n-10^9 <= values <= 10^9',
    'Union of [1, 2, 3] and [2, 3, 4, 5] is [1, 2, 3, 4, 5], whose median is 3.0.',
    2000, 262144, TRUE,
    'import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        if (!sc.hasNextInt()) return;\n        int n1 = sc.nextInt();\n        int n2 = sc.nextInt();\n        TreeSet<Long> set = new TreeSet<>();\n        for (int i = 0; i < n1 + n2; i++) set.add(sc.nextLong());\n        // Compute median and print using Locale.US printf("%.1f%n", median)\n    }\n}',
    'import sys\n\ndef solve():\n    data = sys.stdin.read().split()\n    if not data:\n        return\n    n1, n2 = int(data[0]), int(data[1])\n    vals = sorted(set(map(int, data[2:2+n1+n2])))\n    # Compute median and print with f"{median:.1f}"\n\nif __name__ == "__main__":\n    solve()',
    '#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n1, n2;\n    if (!(cin >> n1 >> n2)) return 0;\n    // Read n1 + n2 numbers, deduplicate, sort, and print median with fixed << setprecision(1)\n    return 0;\n}',
    'O((N1 + N2) log(N1 + N2)) time'
FROM questions q
WHERE q.content_hash = SHA2('V9|CODING|MEDIUM|bridge-union-median', 256)
  AND NOT EXISTS (SELECT 1 FROM coding_problems cp WHERE cp.slug = 'bridge-union-median');

INSERT INTO coding_test_cases (coding_problem_id, input_data, expected_output, is_sample, weight, display_order, edge_case_tag)
SELECT cp.id, tc.inp, tc.outp, tc.samp, tc.wt, tc.ord, tc.tag
FROM coding_problems cp
JOIN (
    SELECT '3 4\n1 2 3\n2 3 4 5' AS inp, '3.0' AS outp, TRUE AS samp, 1 AS wt, 1 AS ord, 'SAMPLE_ODD_UNION' AS tag
    UNION ALL SELECT '3 3\n1 2 3\n3 4 4', '2.5', TRUE, 1, 2, 'SAMPLE_EVEN_UNION'
    UNION ALL SELECT '1 1\n10\n10', '10.0', FALSE, 2, 3, 'SINGLE_DUPLICATE'
    UNION ALL SELECT '4 4\n-5 -2 0 4\n-2 4 6 8', '2.0', FALSE, 2, 4, 'NEGATIVE_AND_EVEN'
    UNION ALL SELECT '2 3\n100 100\n1 50 100', '50.0', FALSE, 2, 5, 'DUPLICATE_COLLAPSE'
) tc
WHERE cp.slug = 'bridge-union-median'
  AND NOT EXISTS (SELECT 1 FROM coding_test_cases ctc WHERE ctc.coding_problem_id = cp.id);

-- C4: Drum Beat Order Restoration (Permutation Cycles LCM - Paper 2 Archetype)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, expected_time_seconds, marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='CODING' AND topic='Arrays & Two Pointers' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'CODING', 'MEDIUM', 'CODING',
    'N dancers numbered 1 through N initially stand in positions 1 through N. On every drum beat, the dancer at position i moves simultaneously to position P[i], where P is a permutation of 1..N. Find the minimum positive number of drum beats required for all dancers to return to their starting positions.',
    'Each permutation decomposes into disjoint cycles. All dancers return simultaneously after LCM of all cycle lengths beats.',
    900, 25.00, 'APPROVED',
    SHA2('V9|CODING|MEDIUM|drum-beat-permutation', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|CODING|MEDIUM|drum-beat-permutation', 256));

INSERT INTO coding_problems (
    question_id, slug, title, input_format, output_format, constraints_text, sample_explanation,
    time_limit_ms, memory_limit_kb, partial_scoring_enabled,
    starter_code_java, starter_code_python, starter_code_cpp, expected_complexity
)
SELECT
    q.id, 'drum-beat-permutation', 'Drum Beat Order Restoration',
    'First line contains integer N.\nSecond line contains N space-separated integers P[1..N] forming a permutation of 1..N.',
    'Print a single integer: the minimum positive number of beats required to restore [1, 2, ..., N].',
    '1 <= N <= 100000\nP is a permutation of 1..N\nAnswer fits in a signed 64-bit integer for all test cases.',
    'For P = [2, 3, 1], the single 3-cycle 1->2->3->1 repeats every 3 beats.',
    2000, 262144, TRUE,
    'import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        if (!sc.hasNextInt()) return;\n        int n = sc.nextInt();\n        int[] p = new int[n + 1];\n        for (int i = 1; i <= n; i++) p[i] = sc.nextInt();\n        // Decompose into disjoint cycles and compute LCM of cycle lengths\n    }\n}',
    'import sys\nimport math\n\ndef solve():\n    data = sys.stdin.read().split()\n    if not data:\n        return\n    n = int(data[0])\n    p = [0] + list(map(int, data[1:1+n]))\n    # Decompose into cycles and compute math.lcm of cycle lengths\n\nif __name__ == "__main__":\n    solve()',
    '#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n;\n    if (!(cin >> n)) return 0;\n    vector<int> p(n + 1);\n    for (int i = 1; i <= n; i++) cin >> p[i];\n    // Decompose into disjoint cycles and compute LCM\n    return 0;\n}',
    'O(N) cycle walk + LCM'
FROM questions q
WHERE q.content_hash = SHA2('V9|CODING|MEDIUM|drum-beat-permutation', 256)
  AND NOT EXISTS (SELECT 1 FROM coding_problems cp WHERE cp.slug = 'drum-beat-permutation');

INSERT INTO coding_test_cases (coding_problem_id, input_data, expected_output, is_sample, weight, display_order, edge_case_tag)
SELECT cp.id, tc.inp, tc.outp, tc.samp, tc.wt, tc.ord, tc.tag
FROM coding_problems cp
JOIN (
    SELECT '3\n2 3 1' AS inp, '3' AS outp, TRUE AS samp, 1 AS wt, 1 AS ord, 'SAMPLE_SINGLE_CYCLE' AS tag
    UNION ALL SELECT '5\n2 3 1 5 4', '6', TRUE, 1, 2, 'SAMPLE_MULTI_CYCLE'
    UNION ALL SELECT '4\n1 2 3 4', '1', FALSE, 2, 3, 'IDENTITY_PERMUTATION'
    UNION ALL SELECT '6\n2 1 4 5 6 3', '4', FALSE, 2, 4, 'DIVISOR_CYCLES'
    UNION ALL SELECT '7\n2 3 1 5 6 7 4', '12', FALSE, 2, 5, 'COPRIME_CYCLES'
) tc
WHERE cp.slug = 'drum-beat-permutation'
  AND NOT EXISTS (SELECT 1 FROM coding_test_cases ctc WHERE ctc.coding_problem_id = cp.id);

-- C5: Checkers Connected Territory Game (BFS/DFS Connected Components + Greedy - Paper 8 Archetype)
INSERT INTO questions (
    category_id, source_id, section, difficulty, question_type,
    question_text, explanation, expected_time_seconds, marks, status, content_hash
)
SELECT
    (SELECT id FROM question_categories WHERE section='CODING' AND topic='Matrices & Graphs' LIMIT 1),
    (SELECT id FROM question_sources WHERE source_type='REPORTED_PATTERN' LIMIT 1),
    'CODING', 'HARD', 'CODING',
    'Two players compete on an N x M binary board where 1 denotes an occupied cell and 0 denotes an empty cell. Two occupied cells belong to the same island if they touch orthogonally (up, down, left, or right). Players take turns claiming one complete remaining island at a time, starting with Player 1, and both play greedily by always picking the largest available island. Print Player 2''s total captured cell count.',
    'Find all 4-directional connected component sizes via BFS/DFS, sort sizes descending, and sum every second component (indices 1, 3, 5, ...).',
    1200, 25.00, 'APPROVED',
    SHA2('V9|CODING|HARD|checkers-connected-capture', 256)
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE content_hash = SHA2('V9|CODING|HARD|checkers-connected-capture', 256));

INSERT INTO coding_problems (
    question_id, slug, title, input_format, output_format, constraints_text, sample_explanation,
    time_limit_ms, memory_limit_kb, partial_scoring_enabled,
    starter_code_java, starter_code_python, starter_code_cpp, expected_complexity
)
SELECT
    q.id, 'checkers-connected-capture', 'Checkers Connected Territory Game',
    'First line contains two integers N and M.\nNext N lines each contain M space-separated integers (0 or 1).',
    'Print a single integer representing Player 2''s total captured cells.',
    '1 <= N, M <= 500\nGrid values are 0 or 1.',
    'Islands have sizes [4, 3, 1, 1]. Player 1 picks 4 and 1 (total 5); Player 2 picks 3 and 1 (total 4).',
    2000, 262144, TRUE,
    'import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        if (!sc.hasNextInt()) return;\n        int n = sc.nextInt(), m = sc.nextInt();\n        int[][] grid = new int[n][m];\n        for (int i = 0; i < n; i++)\n            for (int j = 0; j < m; j++) grid[i][j] = sc.nextInt();\n        // Run BFS/DFS to collect 4-connected island sizes, sort descending, sum indices 1, 3, 5...\n    }\n}',
    'import sys\nfrom collections import deque\n\ndef solve():\n    data = sys.stdin.read().split()\n    if not data:\n        return\n    n, m = int(data[0]), int(data[1])\n    vals = list(map(int, data[2:]))\n    grid = [vals[i*m:(i+1)*m] for i in range(n)]\n    # Run BFS/DFS, sort component sizes descending, sum sizes[1::2]\n\nif __name__ == "__main__":\n    solve()',
    '#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int n, m;\n    if (!(cin >> n >> m)) return 0;\n    vector<vector<int>> grid(n, vector<int>(m));\n    for (int i = 0; i < n; i++)\n        for (int j = 0; j < m; j++) cin >> grid[i][j];\n    // Run BFS/DFS, sort sizes descending, sum odd-indexed sizes\n    return 0;\n}',
    'O(N*M + K log K) where K is island count'
FROM questions q
WHERE q.content_hash = SHA2('V9|CODING|HARD|checkers-connected-capture', 256)
  AND NOT EXISTS (SELECT 1 FROM coding_problems cp WHERE cp.slug = 'checkers-connected-capture');

INSERT INTO coding_test_cases (coding_problem_id, input_data, expected_output, is_sample, weight, display_order, edge_case_tag)
SELECT cp.id, tc.inp, tc.outp, tc.samp, tc.wt, tc.ord, tc.tag
FROM coding_problems cp
JOIN (
    SELECT '4 4\n1 0 0 1\n1 1 0 0\n0 0 1 1\n1 0 1 1' AS inp, '4' AS outp, TRUE AS samp, 1 AS wt, 1 AS ord, 'SAMPLE_BASIC' AS tag
    UNION ALL SELECT '2 3\n1 1 0\n0 1 1', '0', TRUE, 1, 2, 'SAMPLE_SINGLE_ISLAND'
    UNION ALL SELECT '3 3\n0 0 0\n0 0 0\n0 0 0', '0', FALSE, 2, 3, 'EMPTY_GRID'
    UNION ALL SELECT '3 3\n1 0 1\n0 1 0\n1 0 1', '2', FALSE, 2, 4, 'DIAGONALS_SEPARATE'
    UNION ALL SELECT '2 5\n1 1 0 1 1\n1 0 0 0 1', '3', FALSE, 2, 5, 'EQUAL_ISLANDS'
) tc
WHERE cp.slug = 'checkers-connected-capture'
  AND NOT EXISTS (SELECT 1 FROM coding_test_cases ctc WHERE ctc.coding_problem_id = cp.id);
