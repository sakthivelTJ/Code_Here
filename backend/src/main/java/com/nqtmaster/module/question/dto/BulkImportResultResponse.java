package com.nqtmaster.module.question.dto;

import java.util.List;

public record BulkImportResultResponse(
        int totalReceived,
        int importedCount,
        int skippedDuplicateCount,
        int failedCount,
        List<String> errors
) {
}
