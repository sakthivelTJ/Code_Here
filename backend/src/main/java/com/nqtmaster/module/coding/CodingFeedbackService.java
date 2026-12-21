package com.nqtmaster.module.coding;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CodingFeedbackService {

    private static final Pattern LOOP_PATTERN = Pattern.compile("\\b(for|while)\\s*\\(");

    public String analyzeSubmission(
            CodingProblem problem,
            CodingLanguage language,
            String sourceCode,
            CodingVerdict verdict,
            int passedCases,
            int totalCases,
            List<String> failedEdgeTags
    ) {
        if (verdict == CodingVerdict.SANDBOX_UNAVAILABLE) {
            return "Coding execution sandbox is currently offline or disabled. Configure OnlineCompiler (ONLINECOMPILER_ENABLED=true) or Judge0 (JUDGE0_ENABLED=true) to evaluate submissions.";
        }
        if (verdict == CodingVerdict.COMPILATION_ERROR) {
            return "Compilation failed. Review syntax, missing imports, or class name (use 'public class Main' for Java).";
        }
        if (verdict == CodingVerdict.RUNTIME_ERROR) {
            return "Runtime error occurred. Check array bounds, null references, division by zero, and input scanning.";
        }

        List<String> notes = new ArrayList<>();
        notes.add(String.format("Your solution passed %d out of %d test cases.", passedCases, totalCases));

        if (!failedEdgeTags.isEmpty()) {
            Set<String> uniqueTags = new LinkedHashSet<>();
            for (String tag : failedEdgeTags) {
                uniqueTags.add(humanizeTag(tag));
            }
            notes.add("Likely edge cases missed: " + String.join(", ", uniqueTags) + ".");
        }

        int loopCount = countLoops(sourceCode);
        boolean usesHashing = sourceCode.contains("HashMap")
                || sourceCode.contains("HashSet")
                || sourceCode.contains("unordered_map")
                || sourceCode.contains("unordered_set")
                || (language == CodingLanguage.PYTHON_3
                        && (sourceCode.contains("dict(") || sourceCode.contains("set(") || sourceCode.contains("= {}")));

        if (loopCount >= 2 && !usesHashing && verdict != CodingVerdict.ACCEPTED) {
            notes.add("Your implementation appears to use multiple/nested loops (~O(N^2)). Consider a HashMap/HashSet or two-pointer approach to target "
                    + (problem.getExpectedComplexity() != null ? problem.getExpectedComplexity() : "O(N)") + ".");
        } else if (verdict == CodingVerdict.TIME_LIMIT_EXCEEDED) {
            notes.add("Time limit exceeded. Avoid brute-force scanning and optimize toward "
                    + (problem.getExpectedComplexity() != null ? problem.getExpectedComplexity() : "linear/log-linear time") + ".");
        }

        if ((language == CodingLanguage.JAVA_11 || language == CodingLanguage.JAVA_17 || language == CodingLanguage.JAVA_21)
                && sourceCode.contains("int ") && !sourceCode.contains("long ")
                && problem.getConstraintsText().contains("10^9")) {
            notes.add("Watch out for 32-bit integer overflow on constraints up to 10^9; prefer 'long' for sums and counts.");
        }

        if (verdict == CodingVerdict.ACCEPTED) {
            notes.add("All sample and hidden test cases passed! Expected optimal complexity: "
                    + (problem.getExpectedComplexity() != null ? problem.getExpectedComplexity() : "Optimal") + ".");
        }

        return String.join(" ", notes);
    }

    private int countLoops(String code) {
        if (code == null) return 0;
        Matcher m = LOOP_PATTERN.matcher(code);
        int count = 0;
        while (m.find()) count++;
        return count;
    }

    private String humanizeTag(String tag) {
        if (tag == null || tag.isBlank()) return "boundary inputs";
        return tag.toLowerCase().replace('_', ' ');
    }
}
