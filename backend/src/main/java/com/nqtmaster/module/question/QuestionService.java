package com.nqtmaster.module.question;

import com.nqtmaster.common.dto.PagedResponse;
import com.nqtmaster.common.exception.ApiException;
import com.nqtmaster.common.exception.DuplicateResourceException;
import com.nqtmaster.common.exception.ResourceNotFoundException;
import com.nqtmaster.module.question.dto.*;
import com.nqtmaster.module.user.User;
import com.nqtmaster.module.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final QuestionCategoryRepository categoryRepository;
    private final QuestionSourceRepository sourceRepository;
    private final UserRepository userRepository;

    public QuestionService(
            QuestionRepository questionRepository,
            QuestionCategoryRepository categoryRepository,
            QuestionSourceRepository sourceRepository,
            UserRepository userRepository
    ) {
        this.questionRepository = questionRepository;
        this.categoryRepository = categoryRepository;
        this.sourceRepository = sourceRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<QuestionResponse> listQuestions(
            ExamSection section,
            DifficultyLevel difficulty,
            QuestionStatus status,
            SourceType sourceType,
            String topic,
            String search,
            int page,
            int size,
            boolean isAdmin
    ) {
        // Non-admin candidates only view APPROVED questions without answer keys
        QuestionStatus effectiveStatus = isAdmin ? status : QuestionStatus.APPROVED;
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        var spec = QuestionSpecifications.withFilters(section, difficulty, effectiveStatus, sourceType, topic, search);
        return PagedResponse.from(
                questionRepository.findAll(spec, pageable)
                        .map(q -> QuestionResponse.from(q, isAdmin))
        );
    }

    @Transactional(readOnly = true)
    public QuestionResponse getQuestion(Long id, boolean isAdmin) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with id: " + id));
        if (!isAdmin && question.getStatus() != QuestionStatus.APPROVED) {
            throw new ResourceNotFoundException("Question not found with id: " + id);
        }
        return QuestionResponse.from(question, isAdmin);
    }

    @Transactional
    public QuestionResponse createQuestion(CreateQuestionRequest request, String creatorEmail) {
        validateQuestionRequest(request);
        String contentHash = QuestionHashUtil.computeContentHash(
                request.section(), request.difficulty(), request.questionText()
        );
        if (questionRepository.existsByContentHash(contentHash)) {
            throw new DuplicateResourceException("A question with the same section, difficulty, and text already exists.");
        }

        User creator = userRepository.findByEmailIgnoreCase(creatorEmail).orElse(null);
        Question question = new Question();
        applyRequest(question, request, contentHash, creator);

        Question saved = questionRepository.save(question);
        return QuestionResponse.from(saved, true);
    }

    @Transactional
    public QuestionResponse updateQuestion(Long id, CreateQuestionRequest request) {
        validateQuestionRequest(request);
        Question existing = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with id: " + id));

        String contentHash = QuestionHashUtil.computeContentHash(
                request.section(), request.difficulty(), request.questionText()
        );
        if (questionRepository.existsByContentHashAndIdNot(contentHash, id)) {
            throw new DuplicateResourceException("Another question with the same section, difficulty, and text already exists.");
        }

        applyRequest(existing, request, contentHash, existing.getCreatedBy());
        Question saved = questionRepository.save(existing);
        return QuestionResponse.from(saved, true);
    }

    @Transactional
    public QuestionResponse updateStatus(Long id, QuestionStatus newStatus) {
        Question existing = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with id: " + id));
        existing.setStatus(newStatus);
        Question saved = questionRepository.save(existing);
        return QuestionResponse.from(saved, true);
    }

    @Transactional
    public void deleteQuestion(Long id) {
        Question existing = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found with id: " + id));
        questionRepository.delete(existing);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories(ExamSection section) {
        List<QuestionCategory> categories = (section == null)
                ? categoryRepository.findAllByOrderBySectionAscTopicAscSubtopicAsc()
                : categoryRepository.findBySectionOrderByTopicAscSubtopicAsc(section);
        return categories.stream()
                .map(c -> new CategoryResponse(c.getId(), c.getSection(), c.getTopic(), c.getSubtopic(), c.getDescription()))
                .toList();
    }

    @Transactional(readOnly = true)
    public QuestionBankStatsResponse getStats() {
        long approved = questionRepository.countByStatus(QuestionStatus.APPROVED);
        long pending = questionRepository.countByStatus(QuestionStatus.PENDING);
        long rejected = questionRepository.countByStatus(QuestionStatus.REJECTED);
        long archived = questionRepository.countByStatus(QuestionStatus.ARCHIVED);

        Map<String, Long> bySection = new LinkedHashMap<>();
        for (ExamSection sec : ExamSection.values()) {
            bySection.put(sec.name(), 0L);
        }
        for (Object[] row : questionRepository.countGroupedBySection(QuestionStatus.APPROVED)) {
            bySection.put(((ExamSection) row[0]).name(), ((Number) row[1]).longValue());
        }

        Map<String, Long> byDifficulty = new LinkedHashMap<>();
        for (DifficultyLevel diff : DifficultyLevel.values()) {
            byDifficulty.put(diff.name(), 0L);
        }
        for (Object[] row : questionRepository.countGroupedByDifficulty(QuestionStatus.APPROVED)) {
            byDifficulty.put(((DifficultyLevel) row[0]).name(), ((Number) row[1]).longValue());
        }

        return new QuestionBankStatsResponse(approved, pending, rejected, archived, bySection, byDifficulty);
    }

    @Transactional
    public BulkImportResultResponse importJson(List<CreateQuestionRequest> requests, String creatorEmail) {
        if (requests == null || requests.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Import payload must contain at least one question.");
        }
        int imported = 0;
        int skippedDup = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();

        User creator = userRepository.findByEmailIgnoreCase(creatorEmail).orElse(null);

        for (int i = 0; i < requests.size(); i++) {
            CreateQuestionRequest req = requests.get(i);
            try {
                validateQuestionRequest(req);
                String hash = QuestionHashUtil.computeContentHash(req.section(), req.difficulty(), req.questionText());
                if (questionRepository.existsByContentHash(hash)) {
                    skippedDup++;
                    continue;
                }
                Question q = new Question();
                applyRequest(q, req, hash, creator);
                questionRepository.save(q);
                imported++;
            } catch (Exception ex) {
                failed++;
                if (errors.size() < 20) {
                    errors.add("Item #" + (i + 1) + ": " + ex.getMessage());
                }
            }
        }

        return new BulkImportResultResponse(requests.size(), imported, skippedDup, failed, errors);
    }

    @Transactional
    public BulkImportResultResponse importCsv(MultipartFile file, String creatorEmail) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CSV file is empty or missing.");
        }
        List<CsvQuestionParser.ParsedRow> parsedRows;
        try {
            parsedRows = CsvQuestionParser.parse(file.getInputStream());
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to read CSV file: " + ex.getMessage());
        }

        if (parsedRows.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CSV file contains no data rows.");
        }

        int imported = 0;
        int skippedDup = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();
        User creator = userRepository.findByEmailIgnoreCase(creatorEmail).orElse(null);

        for (CsvQuestionParser.ParsedRow row : parsedRows) {
            if (row.error() != null) {
                failed++;
                if (errors.size() < 20) {
                    errors.add(row.error());
                }
                continue;
            }
            try {
                CreateQuestionRequest req = row.request();
                validateQuestionRequest(req);
                String hash = QuestionHashUtil.computeContentHash(req.section(), req.difficulty(), req.questionText());
                if (questionRepository.existsByContentHash(hash)) {
                    skippedDup++;
                    continue;
                }
                Question q = new Question();
                applyRequest(q, req, hash, creator);
                questionRepository.save(q);
                imported++;
            } catch (Exception ex) {
                failed++;
                if (errors.size() < 20) {
                    errors.add("Row " + row.rowNumber() + ": " + ex.getMessage());
                }
            }
        }

        return new BulkImportResultResponse(parsedRows.size(), imported, skippedDup, failed, errors);
    }

    private void validateQuestionRequest(CreateQuestionRequest req) {
        QuestionType type = req.questionType() != null ? req.questionType() : QuestionType.MCQ;
        if (type == QuestionType.MCQ) {
            List<QuestionOptionRequest> opts = req.options();
            if (opts == null || opts.size() < 2 || opts.size() > 6) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "MCQ questions must provide between 2 and 6 options.");
            }
            long correctCount = opts.stream().filter(QuestionOptionRequest::correct).count();
            if (correctCount != 1) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "MCQ questions must have exactly one correct option.");
            }
            Set<String> uniqueTexts = new HashSet<>();
            for (QuestionOptionRequest opt : opts) {
                String normalized = opt.optionText().trim().toLowerCase();
                if (!uniqueTexts.add(normalized)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Duplicate option text detected: '" + opt.optionText() + "'");
                }
            }
        }
    }

    private void applyRequest(
            Question question,
            CreateQuestionRequest req,
            String contentHash,
            User creator
    ) {
        String topic = req.topic().trim();
        String subtopic = (req.subtopic() != null && !req.subtopic().isBlank()) ? req.subtopic().trim() : "General";

        QuestionCategory category = categoryRepository
                .findFirstBySectionAndTopicIgnoreCaseAndSubtopicIgnoreCase(req.section(), topic, subtopic)
                .or(() -> categoryRepository.findFirstBySectionAndTopicIgnoreCase(req.section(), topic))
                .orElseGet(() -> {
                    QuestionCategory created = new QuestionCategory();
                    created.setSection(req.section());
                    created.setTopic(topic);
                    created.setSubtopic(subtopic);
                    return categoryRepository.save(created);
                });

        SourceType effectiveSourceType = req.sourceType() != null ? req.sourceType() : SourceType.ADMIN_ADDED;
        QuestionSource source = sourceRepository.findBySourceType(effectiveSourceType)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unsupported question source: " + effectiveSourceType));

        question.setCategory(category);
        question.setSource(source);
        question.setSection(req.section());
        question.setDifficulty(req.difficulty());
        question.setQuestionType(req.questionType() != null ? req.questionType() : QuestionType.MCQ);
        question.setStatus(req.status() != null ? req.status() : QuestionStatus.APPROVED);
        question.setQuestionText(req.questionText().trim());
        question.setExplanation(req.explanation() != null ? req.explanation().trim() : null);
        question.setSolutionSteps(req.solutionSteps() != null ? req.solutionSteps().trim() : null);
        question.setFormulaHint(req.formulaHint() != null ? req.formulaHint().trim() : null);
        question.setExpectedTimeSeconds(req.expectedTimeSeconds() != null ? req.expectedTimeSeconds() : 60);
        question.setMarks(req.marks() != null ? req.marks() : BigDecimal.ONE);
        question.setNegativeMarks(req.negativeMarks() != null ? req.negativeMarks() : BigDecimal.ZERO);
        question.setContentHash(contentHash);
        question.setCreatedBy(creator);

        List<QuestionOption> optionEntities = new ArrayList<>();
        if (req.options() != null) {
            for (int i = 0; i < req.options().size(); i++) {
                QuestionOptionRequest optReq = req.options().get(i);
                QuestionOption opt = new QuestionOption();
                opt.setOptionLabel(String.valueOf((char) ('A' + i)));
                opt.setOptionText(optReq.optionText().trim());
                opt.setCorrect(optReq.correct());
                opt.setDisplayOrder(i + 1);
                optionEntities.add(opt);
            }
        }
        question.replaceOptions(optionEntities);
    }
}
