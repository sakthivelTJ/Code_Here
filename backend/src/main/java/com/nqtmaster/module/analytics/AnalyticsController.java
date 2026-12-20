package com.nqtmaster.module.analytics;

import com.nqtmaster.module.analytics.dto.AdaptiveToggleRequest;
import com.nqtmaster.module.analytics.dto.AnalyticsDashboardResponse;
import com.nqtmaster.module.analytics.dto.RecommendationsResponse;
import com.nqtmaster.module.analytics.dto.WeaknessReportResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AnalyticsDashboardResponse> getDashboard(Authentication authentication) {
        return ResponseEntity.ok(analyticsService.getDashboard(authentication.getName()));
    }

    @GetMapping("/performance")
    public ResponseEntity<AnalyticsDashboardResponse> getPerformance(Authentication authentication) {
        return ResponseEntity.ok(analyticsService.getDashboard(authentication.getName()));
    }

    @GetMapping("/weaknesses")
    public ResponseEntity<WeaknessReportResponse> getWeaknesses(Authentication authentication) {
        return ResponseEntity.ok(analyticsService.getWeaknesses(authentication.getName()));
    }

    @GetMapping("/recommendations")
    public ResponseEntity<RecommendationsResponse> getRecommendations(Authentication authentication) {
        return ResponseEntity.ok(analyticsService.getRecommendations(authentication.getName()));
    }

    @PutMapping("/adaptive")
    public ResponseEntity<List<RecommendationsResponse.AdaptiveProfileDto>> toggleAdaptive(
            @Valid @RequestBody AdaptiveToggleRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                analyticsService.toggleAdaptive(authentication.getName(), request.section(), request.enabled())
        );
    }
}
