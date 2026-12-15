import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { forkJoin, map, of, switchMap } from 'rxjs';
import { API_BASE_URL } from './api-base-url';
import {
  AcademicMaterial,
  AcademicSubject,
  AcademicSubjectDetail,
  AcademicYear,
  CreateAcademicYearRequest,
  CreateMaterialRequest,
  CreateSemesterRequest,
  CreateSubjectRequest,
  Semester,
  SyllabusTopic,
} from './api.types';

@Injectable({ providedIn: 'root' })
export class AcademicsService {
  private readonly http = inject(HttpClient);

  getYears() {
    return this.http.get<AcademicYear[]>(`${API_BASE_URL}/academic-years`);
  }

  getSubjectOptions() {
    return this.getYears().pipe(
      switchMap((years) =>
        years.length
          ? forkJoin(years.map((year) => this.getSemesters(year.id)))
          : of([] as Semester[][]),
      ),
      map((semesterGroups) => semesterGroups.flat()),
      switchMap((semesters) =>
        semesters.length
          ? forkJoin(semesters.map((semester) => this.getSubjects(semester.id)))
          : of([] as AcademicSubject[][]),
      ),
      map((subjectGroups) => subjectGroups.flat()),
    );
  }

  createYear(request: CreateAcademicYearRequest) {
    return this.http.post<AcademicYear>(`${API_BASE_URL}/academic-years`, request);
  }

  getSemesters(yearId: string) {
    return this.http.get<Semester[]>(`${API_BASE_URL}/academic-years/${yearId}/semesters`);
  }

  createSemester(yearId: string, request: CreateSemesterRequest) {
    return this.http.post<Semester>(`${API_BASE_URL}/academic-years/${yearId}/semesters`, request);
  }

  getSubjects(semesterId: string) {
    return this.http.get<AcademicSubject[]>(`${API_BASE_URL}/semesters/${semesterId}/subjects`);
  }

  createSubject(semesterId: string, request: CreateSubjectRequest) {
    return this.http.post<AcademicSubject>(`${API_BASE_URL}/semesters/${semesterId}/subjects`, request);
  }

  getSubject(semesterSubjectId: string) {
    return this.http.get<AcademicSubjectDetail>(`${API_BASE_URL}/semester-subjects/${semesterSubjectId}`);
  }

  createTopic(semesterSubjectId: string, title: string) {
    return this.http.post<SyllabusTopic>(
      `${API_BASE_URL}/semester-subjects/${semesterSubjectId}/syllabus-topics`,
      { title },
    );
  }

  updateTopic(topicId: string, completed: boolean) {
    return this.http.put<SyllabusTopic>(`${API_BASE_URL}/syllabus-topics/${topicId}`, { completed });
  }

  createMaterial(semesterSubjectId: string, request: CreateMaterialRequest) {
    return this.http.post<AcademicMaterial>(
      `${API_BASE_URL}/semester-subjects/${semesterSubjectId}/materials`,
      request,
    );
  }
}
