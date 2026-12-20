package com.nqtmaster.config;

import com.nqtmaster.module.ai.SystemSetting;
import com.nqtmaster.module.ai.SystemSettingRepository;
import com.nqtmaster.module.coding.CodingProblem;
import com.nqtmaster.module.coding.CodingProblemRepository;
import com.nqtmaster.module.coding.CodingTestCase;
import com.nqtmaster.module.exam.Exam;
import com.nqtmaster.module.exam.ExamMode;
import com.nqtmaster.module.exam.ExamRepository;
import com.nqtmaster.module.exam.ExamSectionConfig;
import com.nqtmaster.module.question.*;
import com.nqtmaster.module.user.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final QuestionSourceRepository sourceRepository;
    private final QuestionCategoryRepository categoryRepository;
    private final QuestionRepository questionRepository;
    private final CodingProblemRepository codingProblemRepository;
    private final ExamRepository examRepository;
    private final SystemSettingRepository settingRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public DataInitializer(
            RoleRepository roleRepository,
            UserRepository userRepository,
            QuestionSourceRepository sourceRepository,
            QuestionCategoryRepository categoryRepository,
            QuestionRepository questionRepository,
            CodingProblemRepository codingProblemRepository,
            ExamRepository examRepository,
            SystemSettingRepository settingRepository,
            PasswordEncoder passwordEncoder,
            AppProperties appProperties
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.sourceRepository = sourceRepository;
        this.categoryRepository = categoryRepository;
        this.questionRepository = questionRepository;
        this.codingProblemRepository = codingProblemRepository;
        this.examRepository = examRepository;
        this.settingRepository = settingRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public void run(String... args) {
        ensureRole(RoleName.ROLE_CANDIDATE, "Standard examination candidate");
        Role adminRole = ensureRole(RoleName.ROLE_ADMIN, "Platform administrator");
        seedOptionalAdmin(adminRole);
        ensureQuestionSources();
        ensureStarterCategories();
        ensureStarterExams();
        ensureStarterCodingProblem();
        ensureSystemSettings();
    }

    private Role ensureRole(RoleName roleName, String description) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(new Role(roleName, description)));
    }

    private void seedOptionalAdmin(Role adminRole) {
        String email = appProperties.getAdmin().getEmail();
        String password = appProperties.getAdmin().getPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            return;
        }

        User admin = new User();
        admin.setFullName(appProperties.getAdmin().getFullName());
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(adminRole);
        admin.setEnabled(true);

        UserProfile profile = new UserProfile();
        profile.setTargetRole("Platform Administrator");
        profile.setPreferredLanguage("JAVA_21");
        admin.setProfile(profile);

        userRepository.save(admin);
    }

    private void ensureQuestionSources() {
        ensureSource(SourceType.ADMIN_ADDED, "Admin Curated", "HIGH");
        ensureSource(SourceType.CODE_GENERATED, "Code Generated", "HIGH");
        ensureSource(SourceType.AI_GENERATED, "AI Generated Original", "MEDIUM");
        ensureSource(SourceType.OFFICIAL_SAMPLE, "Official Published Sample", "HIGH");
        ensureSource(SourceType.REPORTED_PATTERN, "Publicly Reported Pattern", "MEDIUM");
        ensureSource(SourceType.PATTERN_INSPIRED, "Pattern-Inspired Original", "HIGH");
    }

    private void ensureSource(SourceType type, String label, String confidence) {
        sourceRepository.findBySourceType(type).orElseGet(() -> {
            QuestionSource source = new QuestionSource();
            source.setSourceType(type);
            source.setLabel(label);
            source.setConfidenceLevel(confidence);
            return sourceRepository.save(source);
        });
    }

    private void ensureStarterCategories() {
        if (categoryRepository.count() > 0) {
            return;
        }
        saveCategory(ExamSection.NUMERICAL, "Percentages", "Successive & Reverse Percentages");
        saveCategory(ExamSection.NUMERICAL, "Time & Work", "Pipes & Cisterns");
        saveCategory(ExamSection.VERBAL, "Grammar & Error Spotting", "Subject-Verb & Tenses");
        saveCategory(ExamSection.REASONING, "Number & Letter Series", "Pattern Recognition");
        saveCategory(ExamSection.ADVANCED_APTITUDE, "Complex Percentages & Ratios", "Multi-Step Quant");
        saveCategory(ExamSection.CODING, "Arrays & Two Pointers", "Traversal & Partitioning");
    }

    private void saveCategory(ExamSection section, String topic, String subtopic) {
        QuestionCategory cat = new QuestionCategory();
        cat.setSection(section);
        cat.setTopic(topic);
        cat.setSubtopic(subtopic);
        categoryRepository.save(cat);
    }

    private void ensureStarterExams() {
        if (examRepository.count() > 0) {
            return;
        }
        Exam quick = new Exam();
        quick.setCode("QUICK_MOCK");
        quick.setTitle("Quick Mock (15 Questions)");
        quick.setDescription("Fast timed aptitude sprint with configurable difficulty mix.");
        quick.setExamMode(ExamMode.REAL_EXAM);
        quick.setTotalDurationMinutes(20);
        quick.setSectionNavigationLocked(false);

        ExamSectionConfig num = new ExamSectionConfig();
        num.setSectionType(ExamSection.NUMERICAL);
        num.setTitle("Quick Numerical Sprint");
        num.setSectionOrder(1);
        num.setQuestionCount(6);
        num.setDurationMinutes(8);
        quick.addSection(num);

        ExamSectionConfig adv = new ExamSectionConfig();
        adv.setSectionType(ExamSection.ADVANCED_APTITUDE);
        adv.setTitle("Quick Advanced Quant");
        adv.setSectionOrder(2);
        adv.setQuestionCount(4);
        adv.setDurationMinutes(7);
        quick.addSection(adv);

        examRepository.save(quick);

        Exam topicPractice = new Exam();
        topicPractice.setCode("TOPIC_PRACTICE");
        topicPractice.setTitle("Topic-Wise Practice");
        topicPractice.setDescription("Untimed mastery practice focused on a single syllabus topic.");
        topicPractice.setExamMode(ExamMode.PRACTICE);
        topicPractice.setTotalDurationMinutes(0);
        topicPractice.setSectionNavigationLocked(false);

        ExamSectionConfig topicSec = new ExamSectionConfig();
        topicSec.setSectionType(ExamSection.NUMERICAL);
        topicSec.setTitle("Topic Practice Drill");
        topicSec.setSectionOrder(1);
        topicSec.setQuestionCount(10);
        topicSec.setDurationMinutes(0);
        topicPractice.addSection(topicSec);

        examRepository.save(topicPractice);
    }

    private void ensureStarterCodingProblem() {
        if (codingProblemRepository.count() > 0) {
            return;
        }
        QuestionCategory codingCat = categoryRepository
                .findFirstBySectionAndTopicIgnoreCase(ExamSection.CODING, "Arrays & Two Pointers")
                .orElseGet(() -> categoryRepository.findAll().get(0));
        QuestionSource adminSrc = sourceRepository.findBySourceType(SourceType.ADMIN_ADDED)
                .orElseThrow();

        Question q = new Question();
        q.setCategory(codingCat);
        q.setSource(adminSrc);
        q.setSection(ExamSection.CODING);
        q.setDifficulty(DifficultyLevel.MEDIUM);
        q.setQuestionType(QuestionType.CODING);
        q.setStatus(QuestionStatus.APPROVED);
        q.setQuestionText("Count pairs (i < j) in an array whose sum equals K.");
        q.setMarks(new java.math.BigDecimal("25.00"));
        q.setContentHash(QuestionHashUtil.computeContentHash(ExamSection.CODING, DifficultyLevel.MEDIUM, q.getQuestionText()));
        q = questionRepository.save(q);

        CodingProblem cp = new CodingProblem();
        cp.setQuestion(q);
        cp.setSlug("pair-sum-count");
        cp.setTitle("Count Pairs With Target Sum");
        cp.setInputFormat("N and K followed by N integers");
        cp.setOutputFormat("Single integer count");
        cp.setConstraintsText("1 <= N <= 10^5, -10^9 <= arr[i] <= 10^9");
        cp.setStarterCodeJava("public class Main { public static void main(String[] args) {} }");
        cp.setStarterCodePython("print(0)");
        cp.setStarterCodeCpp("int main() { return 0; }");
        cp.setExpectedComplexity("O(N) time, O(N) space");

        CodingTestCase sample = new CodingTestCase();
        sample.setCodingProblem(cp);
        sample.setInputData("5 6\n1 5 7 -1 5");
        sample.setExpectedOutput("3");
        sample.setSample(true);
        sample.setWeight(1);
        sample.setDisplayOrder(1);
        sample.setEdgeCaseTag("SAMPLE_BASIC");

        CodingTestCase hidden = new CodingTestCase();
        hidden.setCodingProblem(cp);
        hidden.setInputData("4 2\n1 1 1 1");
        hidden.setExpectedOutput("6");
        hidden.setSample(false);
        hidden.setWeight(2);
        hidden.setDisplayOrder(2);
        hidden.setEdgeCaseTag("DUPLICATES");

        cp.getTestCases().add(sample);
        cp.getTestCases().add(hidden);
        codingProblemRepository.save(cp);
    }

    private void ensureSystemSettings() {
        ensureSetting("min_questions_per_section_difficulty", "10", "Minimum approved questions per section & difficulty");
        ensureSetting("daily_gemini_request_limit", "100", "Maximum Gemini API calls per UTC day");
        ensureSetting("background_generation_enabled", "false", "Enable background pool refill");
        ensureSetting("gemini_requests_today", "0", "Gemini requests used today");
        ensureSetting("gemini_quota_date", "2026-01-01", "UTC date for daily quota reset");
    }

    private void ensureSetting(String key, String value, String desc) {
        if (settingRepository.findBySettingKey(key).isEmpty()) {
            settingRepository.save(new SystemSetting(key, value, desc));
        }
    }
}
