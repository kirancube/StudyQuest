import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';
import { AcademicsService } from '../../core/academics.service';
import { AssessmentService } from '../../core/assessment.service';
import { AuthService } from '../../core/auth.service';
import {
  AcademicSubject,
  AssessmentDetail,
  AssessmentSummary,
  AssessmentType,
  CreateAssessmentRequest,
  ExamAttemptHistory,
  ExamAttemptResult,
  StartExamAttemptResponse,
} from '../../core/api.types';

type QuestionForm = FormGroup<{
  prompt: FormControl<string>;
  options: FormArray<FormControl<string>>;
  correctOptionIndex: FormControl<number>;
  points: FormControl<number>;
}>;

@Component({
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  selector: 'app-assessments-page',
  styleUrl: './assessments-page.scss',
  templateUrl: './assessments-page.html',
})
export class AssessmentsPage implements OnInit, OnDestroy {
  private readonly auth = inject(AuthService);
  private readonly academics = inject(AcademicsService);
  private readonly assessmentApi = inject(AssessmentService);
  private readonly router = inject(Router);
  private countdown: ReturnType<typeof setInterval> | null = null;

  protected readonly subjects = signal<AcademicSubject[]>([]);
  protected readonly assessments = signal<AssessmentSummary[]>([]);
  protected readonly recentAttempts = signal<ExamAttemptHistory[]>([]);
  protected readonly selectedAssessment = signal<AssessmentDetail | null>(null);
  protected readonly activeAttempt = signal<StartExamAttemptResponse | null>(null);
  protected readonly result = signal<ExamAttemptResult | null>(null);
  protected readonly selectedAnswers = signal<Record<string, string>>({});
  protected readonly isLoading = signal(true);
  protected readonly isSaving = signal(false);
  protected readonly isStarting = signal(false);
  protected readonly isSubmitting = signal(false);
  protected readonly pageError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly actionNotice = signal<string | null>(null);
  protected readonly showBuilder = signal(false);
  protected readonly remainingSeconds = signal(0);
  protected readonly displayName = computed(() => this.auth.session()?.displayName ?? 'Adventurer');
  protected readonly initials = computed(() =>
    this.displayName()
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((part) => part[0]?.toUpperCase() ?? '')
      .join(''),
  );
  protected readonly timerLabel = computed(() => {
    const seconds = this.remainingSeconds();
    const minutes = Math.floor(seconds / 60);
    return `${String(minutes).padStart(2, '0')}:${String(seconds % 60).padStart(2, '0')}`;
  });
  protected readonly answeredCount = computed(() => Object.keys(this.selectedAnswers()).length);
  protected readonly recentAverage = computed(() => {
    const submitted = this.recentAttempts().filter((attempt) => attempt.status === 'SUBMITTED');
    if (submitted.length === 0) return null;
    return Math.round(submitted.reduce((total, attempt) => total + attempt.scorePercent, 0) / submitted.length);
  });

  protected readonly assessmentTypes: { value: AssessmentType; label: string }[] = [
    { value: 'QUIZ', label: 'Practice quiz' },
    { value: 'CAT1', label: 'CAT 1' },
    { value: 'CAT2', label: 'CAT 2' },
    { value: 'FAT', label: 'FAT' },
    { value: 'MOCK', label: 'Mock exam' },
  ];

  protected readonly assessmentForm = new FormGroup({
    title: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(140)],
    }),
    semesterSubjectId: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    type: new FormControl<AssessmentType>('QUIZ', { nonNullable: true }),
    durationMinutes: new FormControl(20, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(1), Validators.max(180)],
    }),
    questions: new FormArray<QuestionForm>([], [Validators.minLength(2), Validators.maxLength(50)]),
  });

  ngOnInit(): void {
    this.addQuestion();
    this.addQuestion();
    this.loadPage();
  }

  ngOnDestroy(): void {
    this.stopCountdown();
  }

  protected get questionForms(): FormArray<QuestionForm> {
    return this.assessmentForm.controls.questions;
  }

  protected optionForms(questionIndex: number): FormArray<FormControl<string>> {
    return this.questionForms.at(questionIndex).controls.options;
  }

  protected addQuestion(): void {
    if (this.questionForms.length < 50) this.questionForms.push(this.newQuestionForm());
  }

  protected removeQuestion(index: number): void {
    if (this.questionForms.length > 2) this.questionForms.removeAt(index);
  }

  protected addOption(questionIndex: number): void {
    const optionControls = this.optionForms(questionIndex);
    if (optionControls.length < 6) {
      optionControls.push(new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(500)] }));
    }
  }

  protected removeOption(questionIndex: number, optionIndex: number): void {
    const question = this.questionForms.at(questionIndex);
    const optionControls = question.controls.options;
    if (optionControls.length <= 2) return;
    optionControls.removeAt(optionIndex);
    const correctIndex = question.controls.correctOptionIndex.value;
    if (correctIndex === optionIndex) {
      question.controls.correctOptionIndex.setValue(Math.min(optionIndex, optionControls.length - 1));
    } else if (correctIndex > optionIndex) {
      question.controls.correctOptionIndex.setValue(correctIndex - 1);
    }
  }

  protected loadPage(): void {
    this.isLoading.set(true);
    this.pageError.set(null);
    forkJoin({
      subjects: this.academics.getSubjectOptions(),
      assessments: this.assessmentApi.getAssessments(),
      recentAttempts: this.assessmentApi.getRecentAttempts(),
    }).subscribe({
      next: ({ subjects, assessments, recentAttempts }) => {
        this.subjects.set(subjects);
        this.assessments.set(assessments);
        this.recentAttempts.set(recentAttempts);
        this.isLoading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.pageError.set(this.describeError(error));
        this.isLoading.set(false);
      },
    });
  }

  protected openBuilder(): void {
    this.actionError.set(null);
    this.actionNotice.set(null);
    this.selectedAssessment.set(null);
    this.result.set(null);
    this.showBuilder.set(true);
  }

  protected closeBuilder(): void {
    this.showBuilder.set(false);
    this.actionError.set(null);
  }

  protected createAssessment(): void {
    this.assessmentForm.markAllAsTouched();
    if (this.assessmentForm.invalid || this.isSaving()) return;
    const values = this.assessmentForm.getRawValue();
    const request: CreateAssessmentRequest = {
      title: values.title.trim(),
      semesterSubjectId: values.semesterSubjectId,
      type: values.type,
      durationMinutes: values.durationMinutes,
      questions: values.questions.map((question) => ({
        prompt: question.prompt.trim(),
        options: question.options.map((option) => option.trim()),
        correctOptionIndex: question.correctOptionIndex,
        points: question.points,
      })),
    };
    this.actionError.set(null);
    this.isSaving.set(true);
    this.assessmentApi
      .createAssessment(request)
      .pipe(finalize(() => this.isSaving.set(false)))
      .subscribe({
        next: (assessment) => {
          this.assessments.update((items) => [assessment, ...items]);
          this.showBuilder.set(false);
          this.resetBuilder();
          this.actionNotice.set('Assessment saved. Its answer key stays private until an attempt is submitted.');
        },
        error: (error: HttpErrorResponse) => this.actionError.set(this.describeError(error)),
      });
  }

  protected viewAssessment(summary: AssessmentSummary): void {
    this.actionError.set(null);
    this.actionNotice.set(null);
    this.showBuilder.set(false);
    this.result.set(null);
    this.assessmentApi.getAssessment(summary.id).subscribe({
      next: (assessment) => this.selectedAssessment.set(assessment),
      error: (error: HttpErrorResponse) => this.actionError.set(this.describeError(error)),
    });
  }

  protected startAttempt(assessment: AssessmentDetail): void {
    if (this.isStarting()) return;
    this.actionError.set(null);
    this.isStarting.set(true);
    this.assessmentApi
      .startAttempt(assessment.id)
      .pipe(finalize(() => this.isStarting.set(false)))
      .subscribe({
        next: (attempt) => {
          this.selectedAssessment.set(null);
          this.result.set(null);
          this.selectedAnswers.set({});
          this.activeAttempt.set(attempt);
          this.startCountdown(attempt.expiresAt);
        },
        error: (error: HttpErrorResponse) => this.actionError.set(this.describeError(error)),
      });
  }

  protected selectAnswer(questionId: string, optionId: string): void {
    this.selectedAnswers.update((answers) => ({ ...answers, [questionId]: optionId }));
  }

  protected submitAttempt(): void {
    const attempt = this.activeAttempt();
    if (!attempt || this.isSubmitting()) return;
    this.isSubmitting.set(true);
    this.actionError.set(null);
    const answers = attempt.questions.map((question) => ({
      questionId: question.id,
      selectedOptionId: this.selectedAnswers()[question.id] ?? null,
    }));
    this.assessmentApi
      .submitAttempt(attempt.id, answers)
      .pipe(finalize(() => this.isSubmitting.set(false)))
      .subscribe({
        next: (result) => {
          this.stopCountdown();
          this.activeAttempt.set(null);
          this.result.set(result);
          if (result.status === 'TIMED_OUT') {
            this.actionNotice.set('The time limit ended before the answers reached the server. This attempt was recorded as timed out.');
          }
          this.refreshRecentAttempts();
        },
        error: (error: HttpErrorResponse) => this.actionError.set(this.describeError(error)),
      });
  }

  protected subjectName(subjectLinkId: string): string {
    return this.subjects().find((subject) => subject.semesterSubjectId === subjectLinkId)?.name ?? 'Subject';
  }

  protected typeLabel(type: AssessmentType): string {
    return this.assessmentTypes.find((item) => item.value === type)?.label ?? 'Assessment';
  }

  protected attemptStatusLabel(status: ExamAttemptHistory['status']): string {
    return status === 'TIMED_OUT' ? 'Timed out' : 'Submitted';
  }

  protected choiceLetter(index: number): string {
    return String.fromCharCode(65 + index);
  }

  protected backToAssessments(): void {
    this.result.set(null);
    this.selectedAssessment.set(null);
    this.actionNotice.set(null);
  }

  protected signOut(): void {
    this.auth.signOut();
    void this.router.navigateByUrl('/login');
  }

  private newQuestionForm(): QuestionForm {
    return new FormGroup({
      prompt: new FormControl('', {
        nonNullable: true,
        validators: [Validators.required, Validators.maxLength(1000)],
      }),
      options: new FormArray<FormControl<string>>([
        new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(500)] }),
        new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(500)] }),
      ]),
      correctOptionIndex: new FormControl(0, { nonNullable: true }),
      points: new FormControl(5, {
        nonNullable: true,
        validators: [Validators.required, Validators.min(1), Validators.max(100)],
      }),
    });
  }

  private resetBuilder(): void {
    this.assessmentForm.reset({
      title: '',
      semesterSubjectId: this.subjects()[0]?.semesterSubjectId ?? '',
      type: 'QUIZ',
      durationMinutes: 20,
    });
    this.questionForms.clear();
    this.addQuestion();
    this.addQuestion();
  }

  private refreshRecentAttempts(): void {
    this.assessmentApi.getRecentAttempts().subscribe({
      next: (attempts) => this.recentAttempts.set(attempts),
      error: () => this.actionNotice.set('Your score is saved. Refresh the page later to update recent results.'),
    });
  }

  private startCountdown(expiresAt: string): void {
    this.stopCountdown();
    const update = () => {
      const seconds = Math.max(0, Math.ceil((new Date(expiresAt).getTime() - Date.now()) / 1000));
      this.remainingSeconds.set(seconds);
      if (seconds === 0) {
        this.stopCountdown();
        this.submitAttempt();
      }
    };
    this.countdown = setInterval(update, 1000);
    update();
  }

  private stopCountdown(): void {
    if (this.countdown !== null) clearInterval(this.countdown);
    this.countdown = null;
  }

  private describeError(error: HttpErrorResponse): string {
    const response = error.error as { detail?: string; message?: string } | null;
    if (response?.detail) return response.detail;
    if (response?.message) return response.message;
    if (error.status === 0) return 'The StudyQuest API is unavailable. Check the server and database, then retry.';
    return 'That action could not be completed. Please try again.';
  }
}
