import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { API_BASE_URL } from './api-base-url';
import {
  AssessmentAnswerSubmission,
  AssessmentDetail,
  AssessmentSummary,
  CreateAssessmentRequest,
  ExamAttemptHistory,
  ExamAttemptResult,
  StartExamAttemptResponse,
} from './api.types';

@Injectable({ providedIn: 'root' })
export class AssessmentService {
  private readonly http = inject(HttpClient);

  getAssessments() {
    return this.http.get<AssessmentSummary[]>(`${API_BASE_URL}/assessments`);
  }

  getRecentAttempts() {
    return this.http.get<ExamAttemptHistory[]>(API_BASE_URL + '/exam-attempts');
  }

  getAssessment(assessmentId: string) {
    return this.http.get<AssessmentDetail>(`${API_BASE_URL}/assessments/${assessmentId}`);
  }

  createAssessment(request: CreateAssessmentRequest) {
    return this.http.post<AssessmentDetail>(`${API_BASE_URL}/assessments`, request);
  }

  startAttempt(assessmentId: string) {
    return this.http.post<StartExamAttemptResponse>(
      `${API_BASE_URL}/assessments/${assessmentId}/attempts`,
      {},
    );
  }

  submitAttempt(attemptId: string, answers: AssessmentAnswerSubmission[]) {
    return this.http.post<ExamAttemptResult>(`${API_BASE_URL}/exam-attempts/${attemptId}/submit`, {
      answers,
    });
  }
}
