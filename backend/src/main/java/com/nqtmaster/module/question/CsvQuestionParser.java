package com.nqtmaster.module.question;

import com.nqtmaster.module.question.dto.CreateQuestionRequest;
import com.nqtmaster.module.question.dto.QuestionOptionRequest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class CsvQuestionParser {

    private CsvQuestionParser() {
    }

    public record ParsedRow(int rowNumber, CreateQuestionRequest request, String error) {
    }

    public static List<ParsedRow> parse(InputStream inputStream) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder current = new StringBuilder();
            boolean inQuotes = false;
            int ch;
            while ((ch = reader.read()) != -1) {
                char c = (char) ch;
                if (c == '"') {
                    inQuotes = !inQuotes;
                    current.append(c);
                } else if ((c == '\n' || c == '\r') && !inQuotes) {
                    if (c == '\r') {
                        reader.mark(1);
                        if (reader.read() != '\n') {
                            reader.reset();
                        }
                    }
                    if (!current.isEmpty()) {
                        lines.add(current.toString());
                        current.setLength(0);
                    }
                } else {
                    current.append(c);
                }
            }
            if (!current.isEmpty()) {
                lines.add(current.toString());
            }
        }

        if (lines.isEmpty()) {
            return List.of();
        }

        List<String> headers = splitCsvLine(lines.get(0));
        Map<String, Integer> headerIndex = new HashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            String normalized = headers.get(i).replace("\uFEFF", "").trim().toLowerCase();
            headerIndex.put(normalized, i);
        }

        List<ParsedRow> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int rowNum = i + 1;
            List<String> cols = splitCsvLine(lines.get(i));
            try {
                CreateQuestionRequest req = mapRow(cols, headerIndex);
                rows.add(new ParsedRow(rowNum, req, null));
            } catch (Exception ex) {
                rows.add(new ParsedRow(rowNum, null, "Row " + rowNum + ": " + ex.getMessage()));
            }
        }
        return rows;
    }

    private static CreateQuestionRequest mapRow(List<String> cols, Map<String, Integer> idx) {
        String sectionRaw = requireCol(cols, idx, "section");
        ExamSection section = ExamSection.valueOf(sectionRaw.toUpperCase());

        String topic = requireCol(cols, idx, "topic");
        String subtopic = optionalCol(cols, idx, "subtopic", "General");
        DifficultyLevel difficulty = DifficultyLevel.valueOf(requireCol(cols, idx, "difficulty").toUpperCase());
        String questionText = requireCol(cols, idx, "questiontext");

        String optA = requireCol(cols, idx, "optiona");
        String optB = requireCol(cols, idx, "optionb");
        String optC = optionalCol(cols, idx, "optionc", "");
        String optD = optionalCol(cols, idx, "optiond", "");

        String correctOpt = requireCol(cols, idx, "correctoption").trim().toUpperCase();
        List<QuestionOptionRequest> options = new ArrayList<>();
        options.add(new QuestionOptionRequest(optA, "A".equals(correctOpt)));
        options.add(new QuestionOptionRequest(optB, "B".equals(correctOpt)));
        if (!optC.isBlank()) {
            options.add(new QuestionOptionRequest(optC, "C".equals(correctOpt)));
        }
        if (!optD.isBlank()) {
            options.add(new QuestionOptionRequest(optD, "D".equals(correctOpt)));
        }

        String explanation = optionalCol(cols, idx, "explanation", "");
        String solutionSteps = optionalCol(cols, idx, "solutionsteps", "");
        String formulaHint = optionalCol(cols, idx, "formulahint", "");

        String timeRaw = optionalCol(cols, idx, "expectedtimeseconds", "60");
        Integer expectedTime = Integer.parseInt(timeRaw);

        String marksRaw = optionalCol(cols, idx, "marks", "1.00");
        BigDecimal marks = new BigDecimal(marksRaw);

        String sourceRaw = optionalCol(cols, idx, "sourcetype", "ADMIN_ADDED");
        SourceType sourceType = SourceType.valueOf(sourceRaw.toUpperCase());

        return new CreateQuestionRequest(
                section,
                topic,
                subtopic,
                difficulty,
                QuestionType.MCQ,
                sourceType,
                QuestionStatus.APPROVED,
                questionText,
                explanation,
                solutionSteps,
                formulaHint,
                expectedTime,
                marks,
                BigDecimal.ZERO,
                options
        );
    }

    private static String requireCol(List<String> cols, Map<String, Integer> idx, String key) {
        Integer pos = idx.get(key);
        if (pos == null || pos >= cols.size() || cols.get(pos).isBlank()) {
            throw new IllegalArgumentException("Missing required column '" + key + "'");
        }
        return cols.get(pos).trim();
    }

    private static String optionalCol(List<String> cols, Map<String, Integer> idx, String key, String defaultValue) {
        Integer pos = idx.get(key);
        if (pos == null || pos >= cols.size() || cols.get(pos).isBlank()) {
            return defaultValue;
        }
        return cols.get(pos).trim();
    }

    private static List<String> splitCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());
        return result;
    }
}
