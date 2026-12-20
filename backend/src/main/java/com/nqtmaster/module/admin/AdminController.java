package com.nqtmaster.module.admin;

import com.nqtmaster.common.exception.ApiException;
import com.nqtmaster.module.admin.dto.*;
import com.nqtmaster.module.exam.dto.ExamPackResponse;
import com.nqtmaster.module.question.QuestionStatus;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardResponse> getDashboard() {
        return ResponseEntity.ok(adminService.getDashboard());
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserDto>> listUsers() {
        return ResponseEntity.ok(adminService.listUsers());
    }

    @PatchMapping("/users/{userId}")
    public ResponseEntity<AdminUserDto> updateUser(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateAdminUserRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(adminService.updateUser(userId, request, authentication.getName()));
    }

    @PostMapping("/questions/approve")
    public ResponseEntity<Map<String, Object>> approveQuestions(
            @Valid @RequestBody BatchQuestionIdsRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                adminService.batchModerateQuestions(request.questionIds(), QuestionStatus.APPROVED, authentication.getName())
        );
    }

    @PostMapping("/questions/reject")
    public ResponseEntity<Map<String, Object>> rejectQuestions(
            @Valid @RequestBody BatchQuestionIdsRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                adminService.batchModerateQuestions(request.questionIds(), QuestionStatus.REJECTED, authentication.getName())
        );
    }

    @GetMapping("/exam-packs")
    public ResponseEntity<List<ExamPackResponse>> listExamPacks() {
        return ResponseEntity.ok(adminService.listAllExamPacks());
    }

    @PutMapping("/exam-settings/{examId}")
    public ResponseEntity<ExamPackResponse> updateExamSettingsByPath(
            @PathVariable Long examId,
            @Valid @RequestBody UpdateExamSettingsRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(adminService.updateExamSettings(examId, request, authentication.getName()));
    }

    @PutMapping("/exam-settings")
    public ResponseEntity<ExamPackResponse> updateExamSettings(
            @Valid @RequestBody UpdateExamSettingsRequest request,
            Authentication authentication
    ) {
        if (request.examId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "examId is required");
        }
        return ResponseEntity.ok(adminService.updateExamSettings(request.examId(), request, authentication.getName()));
    }

    @GetMapping("/settings")
    public ResponseEntity<SystemSettingsDto> getSystemSettings() {
        return ResponseEntity.ok(adminService.getSystemSettings());
    }

    @PutMapping("/settings")
    public ResponseEntity<SystemSettingsDto> updateSystemSettings(
            @Valid @RequestBody SystemSettingsDto request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(adminService.updateSystemSettings(request, authentication.getName()));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AdminDashboardResponse.AuditLogDto>> getAuditLogs() {
        return ResponseEntity.ok(adminService.getAuditLogs());
    }
}
