import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { AcademicsService } from './academics.service';
import { API_BASE_URL } from './api-base-url';
import {
  CalendarEvent,
  CreateCalendarEventRequest,
  CreateStudyTaskRequest,
  CreateTimetableEntryRequest,
  StudyTask,
  TimetableEntry,
} from './api.types';

@Injectable({ providedIn: 'root' })
export class ProductivityService {
  private readonly http = inject(HttpClient);
  private readonly academics = inject(AcademicsService);

  getSubjectOptions() {
    return this.academics.getSubjectOptions();
  }

  getTimetable(from: string, through: string) {
    const params = new HttpParams().set('from', from).set('through', through);
    return this.http.get<TimetableEntry[]>(`${API_BASE_URL}/timetable-entries`, { params });
  }

  createTimetableEntry(request: CreateTimetableEntryRequest) {
    return this.http.post<TimetableEntry>(`${API_BASE_URL}/timetable-entries`, request);
  }

  getCalendarEvents(from: string, to: string) {
    const params = new HttpParams().set('from', from).set('to', to);
    return this.http.get<CalendarEvent[]>(`${API_BASE_URL}/calendar-events`, { params });
  }

  createCalendarEvent(request: CreateCalendarEventRequest) {
    return this.http.post<CalendarEvent>(`${API_BASE_URL}/calendar-events`, request);
  }

  getTasks() {
    return this.http.get<StudyTask[]>(`${API_BASE_URL}/tasks`);
  }

  createTask(request: CreateStudyTaskRequest) {
    return this.http.post<StudyTask>(`${API_BASE_URL}/tasks`, request);
  }

  updateTask(taskId: string, completed: boolean) {
    return this.http.put<StudyTask>(`${API_BASE_URL}/tasks/${taskId}`, { completed });
  }
}
