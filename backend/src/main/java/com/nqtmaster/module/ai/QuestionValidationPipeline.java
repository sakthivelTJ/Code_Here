package com.nqtmaster.module.ai;

import com.nqtmaster.module.question.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class QuestionValidationPipeline {

    private final QuestionRepository questionRepository;

    public QuestionValidationPipeline(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    public record ValidationOutcome(
            boolean passed,
            boolean schemaValid,
            boolean fieldsComplete,
            boolean uniqueOptions,
            boolean notDuplicate,
            boolean syllabusRelevant,
            boolean difficultyValid,
            boolean ambiguityCheckPassed,
            boolean independentSolverMatched,
            String rejectionReason
    ) {
    }

    public ValidationOutcome validateCandidate(
            ExamSection section,
            DifficultyLevel difficulty,
            AiProviderClient.GeneratedCandidate candidate,
            AiProviderClient.IndependentSolution independentSolution
    ) {
        boolean schemaValid = candidate != null && candidate.options() != null && candidate.options().size() >= 2;
        if (!schemaValid) {
            return new ValidationOutcome(false, false, false, false, true, true, true, false, false,
                    "Invalid JSON schema or fewer than 2 options.");
        }

        boolean fieldsComplete = !isBlank(candidate.questionText())
                && candidate.questionText().trim().length() >= 12
                && !isBlank(candidate.topic())
                && !isBlank(candidate.explanation())
                && candidate.correctIndex() >= 0
                && candidate.correctIndex() < candidate.options().size();

        boolean uniqueOptions = checkUniqueOptions(candidate.options());
        boolean ambiguityPassed = checkAmbiguity(candidate.questionText(), candidate.options());
        boolean syllabusRelevant = section != null && !isBlank(candidate.topic());
        boolean difficultyValid = difficulty != null;

        String contentHash = QuestionHashUtil.computeContentHash(section, difficulty, candidate.questionText());
        boolean exactDup = questionRepository.existsByContentHash(contentHash);
        boolean fuzzyDup = !exactDup && hasHighSimilarityInSection(section, candidate.questionText());
        boolean notDuplicate = !exactDup && !fuzzyDup;

        boolean independentMatched = independentSolution != null
                && independentSolution.chosenIndex() == candidate.correctIndex();

        List<String> failures = new ArrayList<>();
        if (!fieldsComplete) failures.add("Incomplete mandatory fields or invalid correctIndex");
        if (!uniqueOptions) failures.add("Duplicate or blank options");
        if (!ambiguityPassed) failures.add("Ambiguous or placeholder wording detected");
        if (!notDuplicate) failures.add(exactDup ? "Exact duplicate exists" : "High similarity duplicate exists");
        if (!syllabusRelevant) failures.add("Missing syllabus topic");
        if (!independentMatched) failures.add("Independent AI solver disagreed on correct answer");

        boolean passed = failures.isEmpty();
        return new ValidationOutcome(
                passed,
                true,
                fieldsComplete,
                uniqueOptions,
                notDuplicate,
                syllabusRelevant,
                difficultyValid,
                ambiguityPassed,
                independentMatched,
                passed ? null : String.join("; ", failures)
        );
    }

    private boolean checkUniqueOptions(List<String> options) {
        Set<String> seen = new HashSet<>();
        for (String opt : options) {
            if (isBlank(opt)) return false;
            if (!seen.add(opt.trim().toLowerCase())) return false;
        }
        return true;
    }

    private boolean checkAmbiguity(String questionText, List<String> options) {
        String lower = questionText.toLowerCase();
        if (lower.contains("todo") || lower.contains("???") || lower.contains("[insert")) {
            return false;
        }
        for (String opt : options) {
            String o = opt.toLowerCase();
            if (o.contains("todo") || o.contains("???")) {
                return false;
            }
        }
        return true;
    }

    private boolean hasHighSimilarityInSection(ExamSection section, String candidateText) {
        Set<String> candTokens = tokenize(candidateText);
        if (candTokens.size() < 4) return false;

        List<Question> existing = questionRepository.findApprovedPool(section, null, null);
        for (Question q : existing) {
            Set<String> existingTokens = tokenize(q.getQuestionText());
            double jaccard = jaccardSimilarity(candTokens, existingTokens);
            if (jaccard >= 0.85) {
                return true;
            }
        }
        return false;
    }

    private Set<String> tokenize(String text) {
        String cleaned = text.toLowerCase().replaceAll("[^a-z0-9\\s]", " ");
        Set<String> tokens = new HashSet<>();
        for (String t : cleaned.split("\\s+")) {
            if (t.length() > 2) tokens.add(t);
        }
        return tokens;
    }

    private double jaccardSimilarity(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        int intersection = 0;
        for (String token : a) {
            if (b.contains(token)) intersection++;
        }
        int union = a.size() + b.size() - intersection;
        return union == 0 ? 0.0 : (double) intersection / union;
    }

    private static boolean isBlank(String val) {
        return val == null || val.isBlank();
    }
}
