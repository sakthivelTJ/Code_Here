package com.nqtmaster.module.coding;

public enum CodingLanguage {
    JAVA_11(62, "java", "Java 11"),
    JAVA_17(91, "java", "Java 17"),
    JAVA_21(91, "java", "Java 21"),
    PYTHON_3(71, "python", "Python 3"),
    CPP(54, "cpp", "C++ (GCC)");

    private final int judge0LanguageId;
    private final String monacoLanguage;
    private final String displayName;

    CodingLanguage(int judge0LanguageId, String monacoLanguage, String displayName) {
        this.judge0LanguageId = judge0LanguageId;
        this.monacoLanguage = monacoLanguage;
        this.displayName = displayName;
    }

    public int getJudge0LanguageId() {
        return judge0LanguageId;
    }

    public String getMonacoLanguage() {
        return monacoLanguage;
    }

    public String getDisplayName() {
        return displayName;
    }
}
