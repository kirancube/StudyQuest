import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { API_BASE_URL } from './api-base-url';
import { ProductivityService } from './productivity.service';

describe('ProductivityService', () => {
  let http: HttpTestingController;
  let productivity: ProductivityService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    productivity = TestBed.inject(ProductivityService);
  });

  afterEach(() => http.verify());

  it('loads timetable entries for the requested date range', () => {
    productivity
      .getTimetable('2026-12-07', '2026-12-13')
      .subscribe((entries) => expect(entries).toEqual([]));

    const request = http.expectOne(
      `${API_BASE_URL}/timetable-entries?from=2026-12-07&through=2026-12-13`,
    );
    expect(request.request.method).toBe('GET');
    request.flush([]);
  });

  it('saves calendar events and tasks and updates task completion', () => {
    productivity
      .createCalendarEvent({
        title: 'Calculus exam',
        details: null,
        eventType: 'EXAM',
        semesterSubjectId: null,
        startsAt: '2026-12-10T14:00:00Z',
        endsAt: '2026-12-10T15:00:00Z',
        reminderAt: '2026-12-10T13:30:00Z',
      })
      .subscribe();
    const eventRequest = http.expectOne(`${API_BASE_URL}/calendar-events`);
    expect(eventRequest.request.method).toBe('POST');
    expect(eventRequest.request.body.eventType).toBe('EXAM');
    eventRequest.flush({});

    productivity
      .createTask({
        title: 'Review limits',
        details: null,
        semesterSubjectId: null,
        dueAt: '2026-12-11T18:00:00Z',
        reminderAt: null,
      })
      .subscribe();
    const createTaskRequest = http.expectOne(`${API_BASE_URL}/tasks`);
    expect(createTaskRequest.request.method).toBe('POST');
    createTaskRequest.flush({});

    productivity.updateTask('task-123', true).subscribe();
    const updateTaskRequest = http.expectOne(`${API_BASE_URL}/tasks/task-123`);
    expect(updateTaskRequest.request.method).toBe('PUT');
    expect(updateTaskRequest.request.body).toEqual({ completed: true });
    updateTaskRequest.flush({});
  });
});
