package com.nqtmaster.module.ai;

import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class PatternAnalyzerService {

    public record PatternProfile(
            ExamSection section,
            List<String> commonTopics,
            List<String> repeatedStructures,
            List<String> solvingTechniques,
            String difficultyFocus,
            String disclaimer
    ) {
    }

    private static final String DISCLAIMER =
            "Derived from recurring placement aptitude and coding pattern blueprints for original practice generation; generated items are newly authored variations, not verbatim past exam papers.";

    public List<PatternProfile> getAllProfiles() {
        return List.of(
                getProfile(ExamSection.NUMERICAL),
                getProfile(ExamSection.VERBAL),
                getProfile(ExamSection.REASONING),
                getProfile(ExamSection.ADVANCED_APTITUDE),
                getProfile(ExamSection.CODING)
        );
    }

    public PatternProfile getProfile(ExamSection section) {
        return switch (section) {
            case NUMERICAL -> new PatternProfile(
                    ExamSection.NUMERICAL,
                    List.of(
                            "Averages & Weighted Replacement",
                            "Simple & Compound Interest (Rate Shifts / Split Principal)",
                            "Ratios, Mixtures & Alligation",
                            "Profit, Loss & Successive Discounts",
                            "Time, Speed, Distance & Circular Tracks",
                            "Time & Work / Pipes & Wages",
                            "Number System, HCF-LCM & Remainders",
                            "Mensuration, Statistics & Table DI"
                    ),
                    List.of(
                            "Misrecorded average correction or newcomer weight/mark shift",
                            "CI vs SI multi-year difference, variable yearly SI rates, or GP amount doubling (T to 2T years)",
                            "Mixture draw-and-replace or dishonesty weight-manipulation profit factor",
                            "Speed increasing in arithmetic progression or relative fog/train/circular-track chasing",
                            "2-pipe + drain work or contractor manpower mid-way change & wage sharing",
                            "Bounded LCM with uniform/fixed remainder, grouped data range/variance, multi-year Table DI"
                    ),
                    List.of(
                            "LCM unit-work & pipe rate grid",
                            "Ratio invariance & reverse container simulation",
                            "AP sum formula for hourly speed jumps",
                            "Alligation weighted-mean cross and Base-100 markup/discount chaining",
                            "Exact integer/2-decimal rounding checks before distractor design"
                    ),
                    "45-75s direct multi-step numerical precision with trap distractors (wrong base, additive vs multiplicative %, off-by-one counts)",
                    DISCLAIMER
            );
            case VERBAL -> new PatternProfile(
                    ExamSection.VERBAL,
                    List.of(
                            "Four-Segment Error Identification",
                            "Phrase Replacement / Sentence Improvement",
                            "4-Blank Contextual Idiom Sequence",
                            "4-Blank Academic/Business Cloze Passage",
                            "Sentence Rearrangement & Missing Middle Sentences (S1-P-Q-R-S-S4)",
                            "Reading Comprehension Inference & One-Word Substitution / Spelling"
                    ),
                    List.of(
                            "4-segment split sentence containing one subtle grammar flaw (proximity subject-verb error, redundant 'revert back', 'then' after 'After...', wrong tense with 'since')",
                            "Single highlighted/bracketed phrase requiring idiomatic or preposition fix ('need of the hour', 'come a long way', 'to take upon')",
                            "4-blank business/narrative paragraph matched to 4 numbered idioms with exact 4-digit permutation codes (e.g., 2143) or complete 4-idiom option sets",
                            "S1...S4 outer anchor sentences with 2 middle sentences chosen from P/Q/R",
                            "Short factual/analytical passage testing 'which statement holds / does NOT hold good'"
                    ),
                    List.of(
                            "Track true grammatical head noun across prepositional phrases",
                            "Verify tense-marker pairing ('since' + present perfect, conditional mood)",
                            "Match cause-effect & contrast transitions across blanks and para-jumbles",
                            "Check strict passage support vs unsupported extrapolation in RC"
                    ),
                    "35-60s contextual grammar, collocation, and logical cohesion",
                    DISCLAIMER
            );
            case REASONING -> new PatternProfile(
                    ExamSection.REASONING,
                    List.of(
                            "Letter-Cluster Odd-One-Out & Series Pairs",
                            "Symbol-Coded Blood Relations",
                            "2-Statement & 3-Statement Data Sufficiency",
                            "Rule-Based Eligibility / Decision Making",
                            "Statement, Course of Action & Assumptions",
                            "Letter-Digit Encoding & Column-Word Decoding",
                            "Linear, Circular & Multi-Attribute Seating Puzzles"
                    ),
                    List.of(
                            "Four 4-letter clusters or pair shifts where three follow position arithmetic / opposite pairs (A-Z, B-Y, D-W) and one breaks it",
                            "Operator chain encoding family relations ('A & B means...', 'P @ Q + R $ S') asking exact relation or missing operator",
                            "Candidate profile tested against 4-5 strict criteria plus 2 exception referral clauses (Selected / Rejected / Refer to Chairman)",
                            "Letter-to-number encoding using positional offsets (+1, reverse position 27-pos, vowel-constant retention)",
                            "2- or 3-statement Data Sufficiency testing minimal necessary subset"
                    ),
                    List.of(
                            "Convert letter clusters to 1-26 alphabet indices immediately",
                            "Draw generational gender-tagged tree from coded symbol string",
                            "Audit each eligibility condition & exception clause with a checklist",
                            "Test Data Sufficiency statements strictly in isolation before combining"
                    ),
                    "45-90s rule-accurate deduction and elimination",
                    DISCLAIMER
            );
            case ADVANCED_APTITUDE -> new PatternProfile(
                    ExamSection.ADVANCED_APTITUDE,
                    List.of(
                            "Quadratic/Cubic Roots, Vieta Identities & Nested Inequalities",
                            "Coordinate Geometry, Hyperbola Tangents & 3D Mensuration",
                            "Restricted Permutations, Round Table & Grid Paths",
                            "Conditional Probability & Sequential Game Outcomes",
                            "Multi-Column Financial & Boat-Stream Partial Table DI"
                    ),
                    List.of(
                            "Vieta root transforms (alpha^k + beta^k, reciprocal root expressions, AP cubic roots)",
                            "Nested absolute-value equations/inequalities |x - |x - a|| = b and quadratic-modulus bounds",
                            "Circle chord length, triangle boundary point-count, cube-in-sphere leftover volume",
                            "Independent-event probability equations (P(A and B), P(neither)) or stopping-game odds ('sum 7 before sum 6')",
                            "Partially blank multi-row Upstream/Downstream Boat or Financial Ratio (EPS/CMP/Equity) tables requiring cross-row deduction"
                    ),
                    List.of(
                            "Vieta elementary symmetric polynomials (s1 = alpha+beta, p = alpha*beta)",
                            "Case-split modulus intervals and verify roots back into original equation",
                            "Complementary counting & geometric-series stopping probability p / (p + q)",
                            "Invariant speed linking across shared-stream Table DI rows"
                    ),
                    "75-120s Prime/Digital-level multi-concept synthesis without ambiguity",
                    DISCLAIMER
            );
            case CODING -> new PatternProfile(
                    ExamSection.CODING,
                    List.of(
                            "Arrays, Duplicates & Median Union",
                            "Prefix Sums & Sliding Window Subarrays",
                            "Strings & Character Filtering / Transform",
                            "Grid Connected Components (BFS/DFS) & Matrix Median",
                            "Permutation Cycles & LCM Restorations",
                            "0/1 Knapsack, Alternating-Sign Subsequence & Greedy DP"
                    ),
                    List.of(
                            "Real-world story wrapper (bridges, houses, horses, drums, checkers, fuel containers, merit lists) concealing clean algorithmic core",
                            "Exact 1-based subarray indices [start, end] summing to K or longest subarray strictly < K",
                            "4-directional grid island capture game sorting component sizes descending and summing alternate turns",
                            "0/1 budget knapsack maximizing collected volume/value under capacity constraint K",
                            "Adjacent sign-alternating block picks, adjacent distinct merit count across updates, or permutation cycle LCM"
                    ),
                    List.of(
                            "Normalize problem statement into crisp mathematical input/output invariant",
                            "Choose 64-bit integers (long / long long / int64) whenever sums or LCMs can exceed 2*10^9",
                            "Verify every sample and hidden test output by dry-running the intended optimal algorithm step by step",
                            "Handle N=1, all-equal values, impossible cases (-1 / 0), and strict boundary comparisons (< vs <=)"
                    ),
                    "20-45 min story-framed O(N), O(N log N), or O(N*K) optimal stdin/stdout solutions",
                    DISCLAIMER
            );
        };
    }

    public String buildPromptGuidance(ExamSection section) {
        return buildPromptGuidance(section, "");
    }

    public String buildPromptGuidance(ExamSection section, String topic) {
        PatternProfile p = getProfile(section);
        String topicFocus = buildTopicSpecificGuidance(section, topic);
        return "Common structures: " + String.join("; ", p.repeatedStructures())
                + ". Preferred techniques: " + String.join("; ", p.solvingTechniques())
                + ". Target pacing: " + p.difficultyFocus()
                + (topicFocus.isBlank() ? "" : " Topic blueprint: " + topicFocus)
                + " Quality rule: Verify exact arithmetic/grammar independently so all 4 options are unambiguous and distractors reflect realistic calculation/grammar traps.";
    }

    public String buildCodingPatternGuidance(String topic, DifficultyLevel difficulty) {
        PatternProfile p = getProfile(ExamSection.CODING);
        String topicFocus = buildCodingTopicGuidance(topic);
        return "Pattern archetypes: " + String.join("; ", p.repeatedStructures())
                + ". Expected discipline: " + String.join("; ", p.solvingTechniques())
                + ". Difficulty target (" + difficulty.name() + "): "
                + difficultyExpectation(difficulty)
                + (topicFocus.isBlank() ? "" : " Topic specialization: " + topicFocus)
                + " Strict authoring rules: Frame the challenge with a concise, original practical scenario (never copy published problems verbatim), specify whitespace-clean stdin/stdout, ensure deterministic tie-breaking, avoid float precision bugs by specifying exact integer or fixed-decimal formatting when needed, and dry-run every sample/hidden test output before responding.";
    }

    private String difficultyExpectation(DifficultyLevel difficulty) {
        return switch (difficulty) {
            case EASY -> "Single linear pass, counting, basic frequency/filtering, N <= 10^4, 15-20 min solve.";
            case MEDIUM -> "HashMap/prefix-sum/two-pointer/sorting/BFS-DFS/cycle detection, N <= 10^5, clean edge cases.";
            case HARD -> "Multi-state DP, knapsack/subsequence combinatorics, binary search on answer, or connected-component game strategy with strict time/space bounds.";
            case EXPERT -> "Advanced multi-constraint optimization, 2D matrix rearrangement, modular subsequence combinatorics, or graph/DP hybrids requiring tight O(N log N) bounds.";
        };
    }

    private String buildTopicSpecificGuidance(ExamSection section, String topic) {
        if (topic == null || topic.isBlank()) {
            return "";
        }
        String t = topic.toLowerCase(Locale.ROOT);
        return switch (section) {
            case NUMERICAL -> {
                if (t.contains("average")) yield "Include wrong-entry correction, group replacement, or Nth person exceeding overall mean.";
                if (t.contains("interest") || t.contains("si") || t.contains("ci")) yield "Use multi-period changing rates, half-yearly vs yearly CI gap, or split-principal interest equations.";
                if (t.contains("mixture") || t.contains("ratio") || t.contains("alligation")) yield "Include draw-and-replace dilution, multi-variety cost mixing, or dishonest weight markup.";
                if (t.contains("profit") || t.contains("discount")) yield "Chain discount + markup or split lot margins with exact profit calculation.";
                if (t.contains("speed") || t.contains("distance") || t.contains("train") || t.contains("track")) yield "Use AP hourly speed increases, harmonic mean speeds, relative train/platform, or circular meeting laps.";
                if (t.contains("work") || t.contains("pipe")) yield "Include alternating day shifts, builder+drain pipe, mid-project workforce change, or proportional wage share.";
                if (t.contains("number") || t.contains("lcm") || t.contains("hcf")) yield "Use bounded LCM +/- constant remainder, fraction LCM/HCF, or exact square-tile HCF grid counting.";
                yield "Test multi-step applied arithmetic with clean terminating numbers or clear rounding instructions.";
            }
            case VERBAL -> {
                if (t.contains("idiom") || t.contains("cloze")) yield "Prefer 4-blank cohesive sentences/paragraphs testing exact idiomatic fit or 4-part sequence mapping.";
                if (t.contains("error") || t.contains("grammar") || t.contains("phrase")) yield "Test proximity subject-verb traps, tense-time marker mismatches, redundant words, or preposition collocations.";
                if (t.contains("para") || t.contains("rearrange") || t.contains("sentence")) yield "Anchor flow with clear pronoun/connector links (S1-S4 with P/Q/R middle pair or 4-sentence sequence).";
                if (t.contains("reading") || t.contains("comprehension")) yield "Provide a compact 90-130 word analytical passage and test inference or true/not-supported statement discrimination.";
                yield "Test nuanced contextual vocabulary, grammar accuracy, and cohesive flow.";
            }
            case REASONING -> {
                if (t.contains("blood")) yield "Use symbol-coded relation expressions (+, -, @, $, &) requiring careful left/right direction parsing.";
                if (t.contains("series") || t.contains("odd") || t.contains("letter") || t.contains("coding")) yield "Use alphabet position shifts, opposite-letter sums (27), interleaved numeric increments, or column-coded word mappings.";
                if (t.contains("sufficiency")) yield "Use classic 2-statement or 3-statement Data Sufficiency where candidate must judge whether Statement I alone, II alone, both, or neither suffice.";
                if (t.contains("decision") || t.contains("eligib")) yield "Give 4 crisp eligibility criteria + 1 exception clause + candidate profile asking final committee decision.";
                if (t.contains("seat") || t.contains("puzzle") || t.contains("arrange")) yield "Provide non-ambiguous linear, circular, or attribute-matching clues with unique ordering.";
                yield "Require systematic elimination rather than guesswork.";
            }
            case ADVANCED_APTITUDE -> {
                if (t.contains("algebra") || t.contains("quadratic") || t.contains("inequal")) yield "Use Vieta root symmetric expressions, AP/GP root relations, or nested absolute-value inequalities.";
                if (t.contains("prob") || t.contains("permut") || t.contains("combin")) yield "Use non-adjacent seating/card rules, grid shortest paths, stopping-game odds, or P(A and B)/P(neither) systems.";
                if (t.contains("geom") || t.contains("mensur") || t.contains("coordin")) yield "Test inscribed 3D solids, circle chords/tangents, or integer/bounded region counts.";
                if (t.contains("di") || t.contains("table") || t.contains("data")) yield "Present a compact multi-row/multi-column table with one missing cell deduced from linked totals or boat-stream speeds.";
                yield "Combine two quantitative concepts cleanly with exact single-correct verification.";
            }
            case CODING -> buildCodingTopicGuidance(topic);
        };
    }

    private String buildCodingTopicGuidance(String topic) {
        if (topic == null || topic.isBlank()) {
            return "";
        }
        String t = topic.toLowerCase(Locale.ROOT);
        if (t.contains("prefix") || t.contains("sliding") || t.contains("subarray")) {
            return "Model continuous subarray sum = K (1-based start/end indices), longest subarray with sum < K, or prefix-sum HashMap counting with negative values.";
        }
        if (t.contains("array") || t.contains("two pointer") || t.contains("binary search")) {
            return "Model deduplicated union medians, sorted binary-search bounds, adjacent distinct updates, or two-pointer matching with negative/duplicate handling.";
        }
        if (t.contains("string") || t.contains("hash")) {
            return "Model character-set filtering preserving order, minimum subset-replacement transformation feasibility (-1 if impossible), or frequency parity checks.";
        }
        if (t.contains("matrix") || t.contains("grid") || t.contains("graph") || t.contains("bfs") || t.contains("dfs") || t.contains("tree")) {
            return "Model 4-directional connected component sizing/alternating turn capture on binary grids or row-median rearrangement bounds under tolerance P.";
        }
        if (t.contains("dp") || t.contains("dynamic") || t.contains("knapsack") || t.contains("greedy")) {
            return "Model 0/1 capacity knapsack (budget K vs volume/reward), alternating-sign block maximum subsequence, or subsequence combinatorics modulo 10^9+7.";
        }
        if (t.contains("math") || t.contains("number") || t.contains("bit") || t.contains("cycle")) {
            return "Model permutation cycle decomposition (LCM of cycle lengths), modular subsequence invariants, or bit/divisor constraints using 64-bit arithmetic.";
        }
        return "Frame an authentic stdin/stdout problem requiring optimal algorithmic complexity rather than brute-force loops.";
    }
}
