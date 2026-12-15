package com.studyquest.assessments.service;

import com.studyquest.academics.api.AcademicSubjectAccess;
import com.studyquest.assessments.api.AssessmentAnswerSubmission;
import com.studyquest.assessments.api.AssessmentDetailResponse;
import com.studyquest.assessments.api.AssessmentOptionResponse;
import com.studyquest.assessments.api.AssessmentQuestionResponse;
import com.studyquest.assessments.api.AssessmentSummaryResponse;
import com.studyquest.assessments.api.CreateAssessmentQuestionRequest;
import com.studyquest.assessments.api.CreateAssessmentRequest;
import com.studyquest.assessments.api.ExamAnswerReviewResponse;
import com.studyquest.assessments.api.ExamAttemptHistoryResponse;
import com.studyquest.assessments.api.ExamAttemptResultResponse;
import com.studyquest.assessments.api.StartExamAttemptResponse;
import com.studyquest.assessments.api.SubmitExamAttemptRequest;
import com.studyquest.assessments.model.Assessment;
import com.studyquest.assessments.model.AssessmentOption;
import com.studyquest.assessments.model.AssessmentQuestion;
import com.studyquest.assessments.model.AttemptStatus;
import com.studyquest.assessments.model.ExamAnswer;
import com.studyquest.assessments.model.ExamAttempt;
import com.studyquest.assessments.repository.AssessmentOptionRepository;
import com.studyquest.assessments.repository.AssessmentQuestionRepository;
import com.studyquest.assessments.repository.AssessmentRepository;
import com.studyquest.assessments.repository.ExamAnswerRepository;
import com.studyquest.assessments.repository.ExamAttemptRepository;
import com.studyquest.auth.model.UserAccount;
import com.studyquest.auth.repository.UserAccountRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AssessmentService {

    private final AssessmentRepository assessments;
    private final AssessmentQuestionRepository questions;
    private final AssessmentOptionRepository options;
    private final ExamAttemptRepository attempts;
    private final ExamAnswerRepository answers;
    private final UserAccountRepository users;
    private final AcademicSubjectAccess academicSubjects;

    public AssessmentService(
        AssessmentRepository assessments,
        AssessmentQuestionRepository questions,
        AssessmentOptionRepository options,
        ExamAttemptRepository attempts,
        ExamAnswerRepository answers,
        UserAccountRepository users,
        AcademicSubjectAccess academicSubjects
    ) {
        this.assessments = assessments;
        this.questions = questions;
        this.options = options;
        this.attempts = attempts;
        this.answers = answers;
        this.users = users;
        this.academicSubjects = academicSubjects;
    }

    @Transactional(readOnly = true)
    public List<AssessmentSummaryResponse> list(UUID userId) {
        return assessments.findAllForUser(userId).stream()
            .map(assessment -> new AssessmentSummaryResponse(
                assessment.getId(),
                assessment.getSemesterSubjectId(),
                assessment.getTitle(),
                assessment.getType(),
                assessment.getDurationMinutes(),
                questions.countByAssessmentId(assessment.getId()),
                assessment.getCreatedAt()
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ExamAttemptHistoryResponse> recentAttemptHistory(UUID userId) {
        return attempts.findRecentResultsForUser(userId, AttemptStatus.IN_PROGRESS, PageRequest.of(0, 20)).stream()
            .map(attempt -> new ExamAttemptHistoryResponse(
                attempt.getId(),
                attempt.getAssessment().getId(),
                attempt.getAssessment().getTitle(),
                attempt.getAssessment().getType(),
                attempt.getStatus(),
                attempt.getEarnedPoints(),
                attempt.getMaxPoints(),
                attempt.getEarnedPoints() * 100 / attempt.getMaxPoints(),
                attempt.getStartedAt(),
                attempt.getFinishedAt()
            ))
            .toList();
    }

    @Transactional
    public AssessmentDetailResponse create(UUID userId, CreateAssessmentRequest request) {
        if (!academicSubjects.isSubjectLinkOwnedBy(userId, request.semesterSubjectId())) {
            throw notFound("Subject not found.");
        }
        if (request.questions().stream().anyMatch(question -> question.correctOptionIndex() >= question.options().size())) {
            throw badRequest("Each correct answer must match one of its question options.");
        }

        UserAccount owner = users.findById(userId)
            .orElseThrow(() -> notFound("Account not found."));
        Assessment assessment = assessments.save(new Assessment(
            owner,
            request.semesterSubjectId(),
            request.title().trim(),
            request.type(),
            request.durationMinutes()
        ));

        List<AssessmentQuestion> createdQuestions = new ArrayList<>();
        List<AssessmentOption> createdOptions = new ArrayList<>();
        for (int questionIndex = 0; questionIndex < request.questions().size(); questionIndex++) {
            CreateAssessmentQuestionRequest questionRequest = request.questions().get(questionIndex);
            AssessmentQuestion question = questions.save(new AssessmentQuestion(
                assessment,
                questionRequest.prompt().trim(),
                questionIndex + 1,
                questionRequest.points()
            ));
            createdQuestions.add(question);
            for (int optionIndex = 0; optionIndex < questionRequest.options().size(); optionIndex++) {
                createdOptions.add(new AssessmentOption(
                    question,
                    questionRequest.options().get(optionIndex).trim(),
                    optionIndex + 1,
                    optionIndex == questionRequest.correctOptionIndex()
                ));
            }
        }
        options.saveAll(createdOptions);
        return toDetail(assessment, createdQuestions, createdOptions);
    }

    @Transactional(readOnly = true)
    public AssessmentDetailResponse get(UUID userId, UUID assessmentId) {
        Assessment assessment = findOwnedAssessment(assessmentId, userId);
        List<AssessmentQuestion> assessmentQuestions = questions.findAllByAssessmentIdOrderBySortOrder(assessmentId);
        List<AssessmentOption> assessmentOptions = findOptions(assessmentQuestions);
        return toDetail(assessment, assessmentQuestions, assessmentOptions);
    }

    @Transactional
    public StartExamAttemptResponse startAttempt(UUID userId, UUID assessmentId) {
        Assessment assessment = findOwnedAssessment(assessmentId, userId);
        List<AssessmentQuestion> assessmentQuestions = questions.findAllByAssessmentIdOrderBySortOrder(assessmentId);
        List<AssessmentOption> assessmentOptions = findOptions(assessmentQuestions);
        int maxPoints = assessmentQuestions.stream().mapToInt(AssessmentQuestion::getPoints).sum();
        if (assessmentQuestions.isEmpty() || maxPoints < 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This assessment has no scored questions.");
        }

        Instant startedAt = Instant.now();
        Instant expiresAt = startedAt.plus(assessment.getDurationMinutes(), ChronoUnit.MINUTES);
        UserAccount owner = users.findById(userId)
            .orElseThrow(() -> notFound("Account not found."));
        ExamAttempt attempt = attempts.save(new ExamAttempt(assessment, owner, startedAt, expiresAt, maxPoints));
        return new StartExamAttemptResponse(
            attempt.getId(),
            assessment.getId(),
            assessment.getTitle(),
            startedAt,
            expiresAt,
            toQuestionResponses(assessmentQuestions, assessmentOptions)
        );
    }

    @Transactional
    public ExamAttemptResultResponse submitAttempt(
        UUID userId,
        UUID attemptId,
        SubmitExamAttemptRequest request
    ) {
        ExamAttempt attempt = attempts.findOwnedForUpdate(attemptId, userId)
            .orElseThrow(() -> notFound("Assessment attempt not found."));
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            return toResult(attempt, answers.findAllForAttempt(attemptId));
        }

        Instant finishedAt = Instant.now();
        if (!finishedAt.isBefore(attempt.getExpiresAt())) {
            attempt.timeOut(finishedAt);
            return toResult(attempt, List.of());
        }

        List<AssessmentQuestion> assessmentQuestions = questions.findAllByAssessmentIdOrderBySortOrder(
            attempt.getAssessment().getId()
        );
        Map<UUID, AssessmentQuestion> questionById = assessmentQuestions.stream()
            .collect(java.util.stream.Collectors.toMap(AssessmentQuestion::getId, question -> question));
        Map<UUID, AssessmentAnswerSubmission> submissionByQuestion = new LinkedHashMap<>();
        for (AssessmentAnswerSubmission submission : request.answers()) {
            if (submissionByQuestion.putIfAbsent(submission.questionId(), submission) != null) {
                throw badRequest("Submit exactly one answer for each assessment question.");
            }
        }
        if (!submissionByQuestion.keySet().equals(questionById.keySet())) {
            throw badRequest("Submit exactly one answer for each assessment question.");
        }

        List<AssessmentOption> assessmentOptions = findOptions(assessmentQuestions);
        Map<UUID, List<AssessmentOption>> optionsByQuestion = groupOptions(assessmentOptions);
        List<ExamAnswer> savedAnswers = new ArrayList<>();
        int earnedPoints = 0;
        for (AssessmentQuestion question : assessmentQuestions) {
            AssessmentAnswerSubmission submission = submissionByQuestion.get(question.getId());
            AssessmentOption selectedOption = submission.selectedOptionId() == null
                ? null
                : optionsByQuestion.get(question.getId()).stream()
                    .filter(option -> option.getId().equals(submission.selectedOptionId()))
                    .findFirst()
                    .orElseThrow(() -> badRequest("An answer option does not belong to its question."));
            boolean correct = selectedOption != null && selectedOption.isCorrect();
            int pointsAwarded = correct ? question.getPoints() : 0;
            earnedPoints += pointsAwarded;
            savedAnswers.add(new ExamAnswer(attempt, question, selectedOption, correct, pointsAwarded));
        }

        answers.saveAll(savedAnswers);
        attempt.submit(earnedPoints, finishedAt);
        return toResult(attempt, savedAnswers);
    }

    private Assessment findOwnedAssessment(UUID assessmentId, UUID userId) {
        return assessments.findOwned(assessmentId, userId)
            .orElseThrow(() -> notFound("Assessment not found."));
    }

    private List<AssessmentOption> findOptions(List<AssessmentQuestion> assessmentQuestions) {
        if (assessmentQuestions.isEmpty()) {
            return List.of();
        }
        return options.findAllForQuestions(assessmentQuestions.stream().map(AssessmentQuestion::getId).toList());
    }

    private AssessmentDetailResponse toDetail(
        Assessment assessment,
        List<AssessmentQuestion> assessmentQuestions,
        List<AssessmentOption> assessmentOptions
    ) {
        return new AssessmentDetailResponse(
            assessment.getId(),
            assessment.getSemesterSubjectId(),
            assessment.getTitle(),
            assessment.getType(),
            assessment.getDurationMinutes(),
            assessmentQuestions.size(),
            assessment.getCreatedAt(),
            toQuestionResponses(assessmentQuestions, assessmentOptions)
        );
    }

    private List<AssessmentQuestionResponse> toQuestionResponses(
        List<AssessmentQuestion> assessmentQuestions,
        List<AssessmentOption> assessmentOptions
    ) {
        Map<UUID, List<AssessmentOption>> optionsByQuestion = groupOptions(assessmentOptions);
        return assessmentQuestions.stream()
            .map(question -> new AssessmentQuestionResponse(
                question.getId(),
                question.getPrompt(),
                question.getPoints(),
                optionsByQuestion.getOrDefault(question.getId(), List.of()).stream()
                    .map(option -> new AssessmentOptionResponse(option.getId(), option.getText()))
                    .toList()
            ))
            .toList();
    }

    private ExamAttemptResultResponse toResult(ExamAttempt attempt, List<ExamAnswer> attemptAnswers) {
        Map<UUID, AssessmentQuestion> questionById = new HashMap<>();
        attemptAnswers.forEach(answer -> questionById.put(answer.getQuestion().getId(), answer.getQuestion()));
        List<AssessmentOption> attemptOptions = findOptions(List.copyOf(questionById.values()));
        Map<UUID, List<AssessmentOption>> optionsByQuestion = groupOptions(attemptOptions);
        List<ExamAnswerReviewResponse> reviews = attemptAnswers.stream()
            .map(answer -> {
                AssessmentQuestion question = answer.getQuestion();
                AssessmentOption correctOption = optionsByQuestion.getOrDefault(question.getId(), List.of()).stream()
                    .filter(AssessmentOption::isCorrect)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Assessment question has no correct option."));
                AssessmentOption selectedOption = answer.getSelectedOption();
                return new ExamAnswerReviewResponse(
                    question.getId(),
                    question.getPrompt(),
                    selectedOption == null ? null : selectedOption.getId(),
                    selectedOption == null ? null : selectedOption.getText(),
                    correctOption.getId(),
                    correctOption.getText(),
                    answer.isCorrect(),
                    answer.getPointsAwarded(),
                    question.getPoints()
                );
            })
            .toList();
        return new ExamAttemptResultResponse(
            attempt.getId(),
            attempt.getAssessment().getId(),
            attempt.getAssessment().getTitle(),
            attempt.getStatus(),
            attempt.getEarnedPoints(),
            attempt.getMaxPoints(),
            attempt.getEarnedPoints() * 100 / attempt.getMaxPoints(),
            attempt.getFinishedAt(),
            reviews
        );
    }

    private Map<UUID, List<AssessmentOption>> groupOptions(List<AssessmentOption> assessmentOptions) {
        Map<UUID, List<AssessmentOption>> grouped = new HashMap<>();
        for (AssessmentOption option : assessmentOptions) {
            grouped.computeIfAbsent(option.getQuestion().getId(), ignored -> new ArrayList<>()).add(option);
        }
        return grouped;
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
