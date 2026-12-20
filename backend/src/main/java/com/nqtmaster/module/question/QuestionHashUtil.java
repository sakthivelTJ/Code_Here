package com.nqtmaster.module.question;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class QuestionHashUtil {

    private QuestionHashUtil() {
    }

    public static String computeContentHash(ExamSection section, DifficultyLevel difficulty, String questionText) {
        String normalizedText = questionText == null
                ? ""
                : questionText.trim().replaceAll("\\s+", " ").toLowerCase();
        String payload = section.name() + "|" + difficulty.name() + "|" + normalizedText;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
