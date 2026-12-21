package com.nqtmaster.module.admin;

import com.nqtmaster.common.exception.ApiException;
import com.nqtmaster.common.exception.ResourceNotFoundException;
import com.nqtmaster.config.AppProperties;
import com.nqtmaster.module.admin.dto.*;
import com.nqtmaster.module.ai.SystemSetting;
import com.nqtmaster.module.ai.SystemSettingRepository;
import com.nqtmaster.module.coding.CodingSubmission;
import com.nqtmaster.module.coding.CodingSubmissionRepository;
import com.nqtmaster.module.coding.CodingVerdict;
import com.nqtmaster.module.exam.*;
import com.nqtmaster.module.exam.dto.ExamPackResponse;
import com.nqtmaster.module.question.Question;
import com.nqtmaster.module.question.QuestionRepository;
import com.nqtmaster.module.question.QuestionStatus;
import com.nqtmaster.module.user.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final QuestionRepository questionRepository;
    private final ExamRepository examRepository;
    private final ExamAttemptRepository attemptRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final SystemSettingRepository settingRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditLogService auditLogService;
    private final AppProperties appProperties;

    public AdminService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            QuestionRepository questionRepository,
            ExamRepository examRepository,
            ExamAttemptRepository attemptRepository,
            CodingSubmissionRepository codingSubmissionRepository,
            SystemSettingRepository settingRepository,
            AuditLogRepository auditLogRepository,
            AuditLogService auditLogService,
            AppProperties appProperties
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.questionRepository = questionRepository;
        this.examRepository = examRepository;
        this.attemptRepository = attemptRepository;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.settingRepository = settingRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditLogService = auditLogService;
        this.appProperties = appProperties;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        List<User> allUsers = userRepository.findAll();
        long activeUsers = allUsers.stream().filter(User::isEnabled).count();

        List<ExamAttempt> allAttempts = attemptRepository.findAll();
        long submittedAttempts = allAttempts.stream()
                .filter(a -> a.getStatus() == AttemptStatus.SUBMITTED || a.getStatus() == AttemptStatus.TIMED_OUT)
                .count();

        long approvedQ = questionRepository.countByStatus(QuestionStatus.APPROVED);
        long pendingQ = questionRepository.countByStatus(QuestionStatus.PENDING);

        long totalCoding = codingSubmissionRepository.count();
        List<CodingSubmission> recentCoding = codingSubmissionRepository
                .findAll(PageRequest.of(0, 15, Sort.by(Sort.Direction.DESC, "submittedAt")))
                .getContent();
        long acceptedCoding = codingSubmissionRepository.findAll().stream()
                .filter(s -> s.getVerdict() == CodingVerdict.ACCEPTED)
                .count();

        List<AdminDashboardResponse.CodingMonitorItem> codingMonitor = recentCoding.stream()
                .map(s -> new AdminDashboardResponse.CodingMonitorItem(
                        s.getId(),
                        s.getUser().getEmail(),
                        s.getCodingProblem().getTitle(),
                        s.getLanguage().name(),
                        s.getVerdict().name(),
                        s.getPassedCases(),
                        s.getTotalCases(),
                        s.getSubmittedAt()
                ))
                .toList();

        List<AdminDashboardResponse.AuditLogDto> logs = auditLogRepository.findTop30ByOrderByCreatedAtDesc()
                .stream()
                .map(this::toAuditDto)
                .toList();

        return new AdminDashboardResponse(
                allUsers.size(),
                activeUsers,
                allAttempts.size(),
                submittedAttempts,
                approvedQ,
                pendingQ,
                totalCoding,
                acceptedCoding,
                getIntSetting("gemini_requests_today", 0),
                getIntSetting("daily_gemini_request_limit", 100),
                codingMonitor,
                logs
        );
    }

    @Transactional(readOnly = true)
    public List<AdminUserDto> listUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(u -> new AdminUserDto(
                        u.getId(),
                        u.getFullName(),
                        u.getEmail(),
                        u.getRole().getName(),
                        u.isEnabled(),
                        u.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public AdminUserDto updateUser(Long userId, UpdateAdminUserRequest req, String actorEmail) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        if (target.getEmail().equalsIgnoreCase(actorEmail) && Boolean.FALSE.equals(req.enabled())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Administrators cannot disable their own account.");
        }

        if (req.enabled() != null) {
            target.setEnabled(req.enabled());
        }
        if (req.role() != null) {
            Role role = roleRepository.findByName(req.role())
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + req.role()));
            target.setRole(role);
        }

        User saved = userRepository.save(target);
        auditLogService.record(
                actorEmail,
                "UPDATE_USER",
                "users",
                String.valueOf(saved.getId()),
                "Updated user " + saved.getEmail() + " (role=" + saved.getRole().getName() + ", enabled=" + saved.isEnabled() + ")"
        );

        return new AdminUserDto(
                saved.getId(),
                saved.getFullName(),
                saved.getEmail(),
                saved.getRole().getName(),
                saved.isEnabled(),
                saved.getCreatedAt()
        );
    }

    @Transactional
    public Map<String, Object> batchModerateQuestions(List<Long> questionIds, QuestionStatus targetStatus, String actorEmail) {
        List<Question> questions = questionRepository.findAllById(questionIds);
        for (Question q : questions) {
            q.setStatus(targetStatus);
        }
        questionRepository.saveAll(questions);

        auditLogService.record(
                actorEmail,
                targetStatus == QuestionStatus.APPROVED ? "BATCH_APPROVE_QUESTIONS" : "BATCH_REJECT_QUESTIONS",
                "questions",
                questions.size() + " items",
                "Set status to " + targetStatus.name() + " for IDs " + questionIds
        );

        return Map.of(
                "updatedCount", questions.size(),
                "status", targetStatus.name()
        );
    }

    @Transactional(readOnly = true)
    public List<ExamPackResponse> listAllExamPacks() {
        return examRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(ExamPackResponse::from)
                .toList();
    }

    @Transactional
    public ExamPackResponse updateExamSettings(Long examId, UpdateExamSettingsRequest req, String actorEmail) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam pack not found: " + examId));

        exam.setTotalDurationMinutes(req.totalDurationMinutes());
        if (req.examMode() != null) exam.setExamMode(req.examMode());
        if (req.sectionNavigationLocked() != null) exam.setSectionNavigationLocked(req.sectionNavigationLocked());
        if (req.shuffleOptions() != null) exam.setShuffleOptions(req.shuffleOptions());
        if (req.negativeMarkingEnabled() != null) exam.setNegativeMarkingEnabled(req.negativeMarkingEnabled());
        if (req.active() != null) exam.setActive(req.active());

        if (req.sections() != null && !req.sections().isEmpty()) {
            Map<Long, ExamSectionConfig> byId = exam.getSections().stream()
                    .collect(Collectors.toMap(ExamSectionConfig::getId, Function.identity()));
            for (UpdateExamSettingsRequest.SectionUpdateDto secReq : req.sections()) {
                ExamSectionConfig sec = byId.get(secReq.sectionId());
                if (sec != null) {
                    sec.setQuestionCount(secReq.questionCount());
                    sec.setDurationMinutes(secReq.durationMinutes());
                    sec.setMarksPerQuestion(secReq.marksPerQuestion());
                    sec.setNegativeMarksPerQuestion(secReq.negativeMarksPerQuestion());
                }
            }
        }

        Exam saved = examRepository.save(exam);
        auditLogService.record(
                actorEmail,
                "UPDATE_EXAM_SETTINGS",
                "exams",
                saved.getCode(),
                "Updated duration=" + saved.getTotalDurationMinutes() + "m, lock=" + saved.isSectionNavigationLocked()
        );
        return ExamPackResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public SystemSettingsDto getSystemSettings() {
        var gemini = appProperties.getAi().getGemini();
        var openai = appProperties.getAi().getOpenai();
        var judge0 = appProperties.getCoding().getJudge0();
        var onlineCompiler = appProperties.getCoding().getOnlineCompiler();
        boolean aiReady = (openai.isEnabled() && openai.getApiKey() != null && !openai.getApiKey().isBlank())
                || (gemini.isEnabled() && gemini.getApiKey() != null && !gemini.getApiKey().isBlank());
        boolean sandboxReady = (onlineCompiler.isEnabled()
                && onlineCompiler.getApiKey() != null && !onlineCompiler.getApiKey().isBlank())
                || (judge0.isEnabled() && judge0.getApiUrl() != null && !judge0.getApiUrl().isBlank());
        return new SystemSettingsDto(
                getIntSetting("min_questions_per_section_difficulty", 10),
                getIntSetting("daily_gemini_request_limit", 100),
                "true".equalsIgnoreCase(getSettingValue("background_generation_enabled", "false")),
                getIntSetting("gemini_requests_today", 0),
                aiReady,
                sandboxReady
        );
    }

    @Transactional
    public SystemSettingsDto updateSystemSettings(SystemSettingsDto req, String actorEmail) {
        saveSetting("min_questions_per_section_difficulty", String.valueOf(req.minQuestionsPerSectionDifficulty()));
        saveSetting("daily_gemini_request_limit", String.valueOf(req.dailyGeminiRequestLimit()));
        saveSetting("background_generation_enabled", String.valueOf(req.backgroundGenerationEnabled()));

        auditLogService.record(
                actorEmail,
                "UPDATE_SYSTEM_SETTINGS",
                "system_settings",
                "ai_quota",
                "minPool=" + req.minQuestionsPerSectionDifficulty()
                        + ", dailyLimit=" + req.dailyGeminiRequestLimit()
                        + ", bgEnabled=" + req.backgroundGenerationEnabled()
        );
        return getSystemSettings();
    }

    @Transactional(readOnly = true)
    public List<AdminDashboardResponse.AuditLogDto> getAuditLogs() {
        return auditLogRepository.findTop30ByOrderByCreatedAtDesc().stream()
                .map(this::toAuditDto)
                .toList();
    }

    private AdminDashboardResponse.AuditLogDto toAuditDto(AuditLog log) {
        return new AdminDashboardResponse.AuditLogDto(
                log.getId(),
                log.getActorEmail(),
                log.getAction(),
                log.getTargetEntity(),
                log.getTargetId(),
                log.getDetails(),
                log.getCreatedAt()
        );
    }

    private int getIntSetting(String key, int fallback) {
        try {
            return Integer.parseInt(getSettingValue(key, String.valueOf(fallback)));
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private String getSettingValue(String key, String fallback) {
        return settingRepository.findBySettingKey(key)
                .map(SystemSetting::getSettingValue)
                .orElse(fallback);
    }

    private void saveSetting(String key, String value) {
        SystemSetting setting = settingRepository.findBySettingKey(key)
                .orElseGet(() -> new SystemSetting(key, value, key));
        setting.setSettingValue(value);
        settingRepository.save(setting);
    }
}
