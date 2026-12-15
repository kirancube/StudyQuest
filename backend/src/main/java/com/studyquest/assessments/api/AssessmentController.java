package com.studyquest.assessments.api;

import com.studyquest.assessments.service.AssessmentService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AssessmentController {

    private final AssessmentService assessments;

    public AssessmentController(AssessmentService assessments) {
        this.assessments = assessments;
    }

    @GetMapping("/assessments")
    public List<AssessmentSummaryResponse> listAssessments(@AuthenticationPrincipal Jwt jwt) {
        return assessments.list(userId(jwt));
    }

    @GetMapping("/exam-attempts")
    public List<ExamAttemptHistoryResponse> listRecentAttemptHistory(@AuthenticationPrincipal Jwt jwt) {
        return assessments.recentAttemptHistory(userId(jwt));
    }

    @PostMapping("/assessments")
    @ResponseStatus(HttpStatus.CREATED)
    public AssessmentDetailResponse createAssessment(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody CreateAssessmentRequest request
    ) {
        return assessments.create(userId(jwt), request);
    }

    @GetMapping("/assessments/{assessmentId}")
    public AssessmentDetailResponse getAssessment(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID assessmentId
    ) {
        return assessments.get(userId(jwt), assessmentId);
    }

    @PostMapping("/assessments/{assessmentId}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public StartExamAttemptResponse startAttempt(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID assessmentId
    ) {
        return assessments.startAttempt(userId(jwt), assessmentId);
    }

    @PostMapping("/exam-attempts/{attemptId}/submit")
    public ExamAttemptResultResponse submitAttempt(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID attemptId,
        @Valid @RequestBody SubmitExamAttemptRequest request
    ) {
        return assessments.submitAttempt(userId(jwt), attemptId, request);
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
