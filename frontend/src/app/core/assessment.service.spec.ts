import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { API_BASE_URL } from './api-base-url';
import { AssessmentService } from './assessment.service';

describe('AssessmentService', () => {
  let http: HttpTestingController;
  let assessments: AssessmentService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    assessments = TestBed.inject(AssessmentService);
  });

  afterEach(() => http.verify());

  it('loads assessments owned by the signed-in account', () => {
    assessments.getAssessments().subscribe((result) => expect(result).toEqual([]));

    const request = http.expectOne(`${API_BASE_URL}/assessments`);
    expect(request.request.method).toBe('GET');
    request.flush([]);
  });

  it('loads recent completed attempt history', () => {
    assessments.getRecentAttempts().subscribe((result) => expect(result).toEqual([]));

    const request = http.expectOne(API_BASE_URL + '/exam-attempts');
    expect(request.request.method).toBe('GET');
    request.flush([]);
  });

  it('creates an assessment with its question key', () => {
    const body = {
      title: 'Limits checkpoint',
      semesterSubjectId: 'subject-link-1',
      type: 'QUIZ' as const,
      durationMinutes: 20,
      questions: [
        {
          prompt: 'What is 1 + 1?',
          options: ['2', '3'],
          correctOptionIndex: 0,
          points: 5,
        },
        {
          prompt: 'Which is prime?',
          options: ['4', '5', '6'],
          correctOptionIndex: 1,
          points: 10,
        },
      ],
    };
    assessments.createAssessment(body).subscribe();

    const request = http.expectOne(`${API_BASE_URL}/assessments`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(body);
    request.flush({});
  });

  it('starts a timed attempt and submits answers for server scoring', () => {
    assessments.startAttempt('assessment-1').subscribe();
    const startRequest = http.expectOne(`${API_BASE_URL}/assessments/assessment-1/attempts`);
    expect(startRequest.request.method).toBe('POST');
    startRequest.flush({});

    const answers = [
      { questionId: 'question-1', selectedOptionId: 'option-2' },
      { questionId: 'question-2', selectedOptionId: null },
    ];
    assessments.submitAttempt('attempt-1', answers).subscribe();
    const submitRequest = http.expectOne(`${API_BASE_URL}/exam-attempts/attempt-1/submit`);
    expect(submitRequest.request.method).toBe('POST');
    expect(submitRequest.request.body).toEqual({ answers });
    submitRequest.flush({});
  });
});
