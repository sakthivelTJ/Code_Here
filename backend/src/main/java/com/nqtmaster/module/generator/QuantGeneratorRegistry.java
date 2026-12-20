package com.nqtmaster.module.generator;

import com.nqtmaster.module.question.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class QuantGeneratorRegistry {

    private final List<QuantTopicGenerator> generators;
    private final QuestionRepository questionRepository;
    private final QuestionCategoryRepository categoryRepository;
    private final QuestionSourceRepository sourceRepository;

    public QuantGeneratorRegistry(
            List<QuantTopicGenerator> generators,
            QuestionRepository questionRepository,
            QuestionCategoryRepository categoryRepository,
            QuestionSourceRepository sourceRepository
    ) {
        this.generators = generators;
        this.questionRepository = questionRepository;
        this.categoryRepository = categoryRepository;
        this.sourceRepository = sourceRepository;
    }

    public boolean supports(ExamSection section) {
        return generators.stream().anyMatch(g -> g.supportsSection(section));
    }

    public GeneratedQuestionSpec generateSpec(
            ExamSection section,
            DifficultyLevel difficulty,
            String topicFilter,
            Random rng
    ) {
        List<QuantTopicGenerator> eligible = generators.stream()
                .filter(g -> g.supportsSection(section))
                .toList();

        if (eligible.isEmpty()) {
            throw new IllegalArgumentException("No deterministic code generator registered for section " + section);
        }

        if (topicFilter != null && !topicFilter.isBlank()) {
            String needle = topicFilter.trim().toLowerCase();
            List<QuantTopicGenerator> topicMatched = eligible.stream()
                    .filter(g -> g.topicName().toLowerCase().contains(needle))
                    .toList();
            if (!topicMatched.isEmpty()) {
                eligible = topicMatched;
            }
        }

        QuantTopicGenerator chosen = eligible.get(rng.nextInt(eligible.size()));
        return chosen.generate(section, difficulty, rng);
    }

    @Transactional
    public Question generateAndPersistQuestion(
            ExamSection section,
            DifficultyLevel difficulty,
            String topicFilter,
            Random rng,
            BigDecimal marks,
            BigDecimal negativeMarks
    ) {
        QuestionSource codeSource = sourceRepository.findBySourceType(SourceType.CODE_GENERATED)
                .orElseThrow(() -> new IllegalStateException("CODE_GENERATED source missing from question_sources"));

        // Retry a few times with the seeded RNG if a hash collision happens
        for (int attempt = 0; attempt < 10; attempt++) {
            GeneratedQuestionSpec spec = generateSpec(section, difficulty, topicFilter, rng);
            String contentHash = QuestionHashUtil.computeContentHash(spec.section(), spec.difficulty(), spec.questionText());

            Optional<Question> existing = questionRepository.findAll(
                    (root, query, cb) -> cb.equal(root.get("contentHash"), contentHash)
            ).stream().findFirst();

            if (existing.isPresent()) {
                // If already in bank, reuse only on last retry; otherwise try next parameter combination
                if (attempt == 9) {
                    return existing.get();
                }
                continue;
            }

            QuestionCategory category = categoryRepository
                    .findFirstBySectionAndTopicIgnoreCaseAndSubtopicIgnoreCase(spec.section(), spec.topic(), spec.subtopic())
                    .or(() -> categoryRepository.findFirstBySectionAndTopicIgnoreCase(spec.section(), spec.topic()))
                    .orElseGet(() -> {
                        QuestionCategory created = new QuestionCategory();
                        created.setSection(spec.section());
                        created.setTopic(spec.topic());
                        created.setSubtopic(spec.subtopic());
                        return categoryRepository.save(created);
                    });

            Question q = new Question();
            q.setCategory(category);
            q.setSource(codeSource);
            q.setSection(spec.section());
            q.setDifficulty(spec.difficulty());
            q.setQuestionType(QuestionType.MCQ);
            q.setStatus(QuestionStatus.APPROVED);
            q.setQuestionText(spec.questionText());
            q.setExplanation(spec.explanation());
            q.setSolutionSteps(spec.solutionSteps());
            q.setFormulaHint(spec.formulaHint());
            q.setExpectedTimeSeconds(spec.expectedTimeSeconds());
            q.setMarks(marks != null ? marks : BigDecimal.ONE);
            q.setNegativeMarks(negativeMarks != null ? negativeMarks : BigDecimal.ZERO);
            q.setContentHash(contentHash);

            List<QuestionOption> optionEntities = new ArrayList<>();
            for (int i = 0; i < spec.options().size(); i++) {
                GeneratedQuestionSpec.OptionSpec optSpec = spec.options().get(i);
                QuestionOption opt = new QuestionOption();
                opt.setOptionLabel(String.valueOf((char) ('A' + i)));
                opt.setOptionText(optSpec.text());
                opt.setCorrect(optSpec.correct());
                opt.setDisplayOrder(i + 1);
                optionEntities.add(opt);
            }
            q.replaceOptions(optionEntities);

            return questionRepository.save(q);
        }

        throw new IllegalStateException("Unable to generate unique question for " + section);
    }
}
