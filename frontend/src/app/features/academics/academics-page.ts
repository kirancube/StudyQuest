import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize, Observable } from 'rxjs';
import { AcademicsService } from '../../core/academics.service';
import { AcademicSubject, AcademicSubjectDetail, AcademicYear, MaterialType, Semester } from '../../core/api.types';
import { AuthService } from '../../core/auth.service';

type AcademicAction = 'year' | 'semester' | 'subject' | 'topic' | 'material';

@Component({
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  selector: 'app-academics-page',
  styleUrl: './academics-page.scss',
  templateUrl: './academics-page.html',
})
export class AcademicsPage implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly academics = inject(AcademicsService);
  private readonly router = inject(Router);

  protected readonly years = signal<AcademicYear[]>([]);
  protected readonly semesters = signal<Semester[]>([]);
  protected readonly subjects = signal<AcademicSubject[]>([]);
  protected readonly selectedYearId = signal<string | null>(null);
  protected readonly selectedSemesterId = signal<string | null>(null);
  protected readonly selectedSubject = signal<AcademicSubjectDetail | null>(null);
  protected readonly isLoading = signal(true);
  protected readonly saving = signal<AcademicAction | null>(null);
  protected readonly pageError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly actionNotice = signal<string | null>(null);
  protected readonly showYearForm = signal(false);
  protected readonly showSemesterForm = signal(false);
  protected readonly showSubjectForm = signal(false);
  protected readonly showTopicForm = signal(false);
  protected readonly showMaterialForm = signal(false);
  protected readonly completedTopicCount = computed(
    () => this.selectedSubject()?.syllabusTopics.filter((topic) => topic.completed).length ?? 0,
  );
  protected readonly syllabusProgress = computed(() => {
    const topics = this.selectedSubject()?.syllabusTopics.length ?? 0;
    return topics ? Math.round((this.completedTopicCount() / topics) * 100) : 0;
  });
  protected readonly displayName = computed(() => this.auth.session()?.displayName ?? 'Adventurer');
  protected readonly initials = computed(() =>
    this.displayName().trim().split(/\s+/).slice(0, 2).map((part) => part[0]?.toUpperCase() ?? '').join(''),
  );
  protected readonly materialTypes: { value: MaterialType; label: string }[] = [
    { value: 'NOTES', label: 'Notes' },
    { value: 'SLIDES', label: 'Slides' },
    { value: 'VIDEO', label: 'Video' },
    { value: 'LINK', label: 'Link' },
    { value: 'OTHER', label: 'Other' },
  ];

  protected readonly yearForm = new FormGroup({
    name: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(80)] }),
    startDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    endDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });
  protected readonly semesterForm = new FormGroup({
    name: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(80)] }),
    startDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    endDate: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });
  protected readonly subjectForm = new FormGroup({
    name: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(100)] }),
    code: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(24)] }),
    color: new FormControl('#9878FF', { nonNullable: true, validators: [Validators.required] }),
  });
  protected readonly topicForm = new FormGroup({
    title: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(140)] }),
  });
  protected readonly materialForm = new FormGroup({
    title: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(140)] }),
    url: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(2048)] }),
    resourceType: new FormControl<MaterialType>('NOTES', { nonNullable: true }),
  });

  ngOnInit(): void {
    this.loadYears();
  }

  protected loadYears(): void {
    this.pageError.set(null);
    this.isLoading.set(true);
    this.academics.getYears().subscribe({
      next: (years) => {
        this.years.set(years);
        const currentId = this.selectedYearId();
        const yearId = years.some((year) => year.id === currentId) ? currentId : (years[0]?.id ?? null);
        this.selectedYearId.set(yearId);
        if (yearId) {
          this.loadSemesters(yearId);
        } else {
          this.clearSelection();
          this.isLoading.set(false);
        }
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading.set(false);
        this.pageError.set(this.describeError(error));
      },
    });
  }

  protected selectYear(yearId: string): void {
    this.selectedYearId.set(yearId || null);
    this.selectedSemesterId.set(null);
    this.subjects.set([]);
    this.selectedSubject.set(null);
    if (yearId) {
      this.loadSemesters(yearId);
    } else {
      this.semesters.set([]);
      this.isLoading.set(false);
    }
  }

  protected selectSemester(semesterId: string): void {
    this.selectedSemesterId.set(semesterId);
    this.selectedSubject.set(null);
    this.loadSubjects(semesterId);
  }

  protected selectSubject(subject: AcademicSubject): void {
    this.loadSubject(subject.semesterSubjectId);
  }

  protected createYear(): void {
    this.yearForm.markAllAsTouched();
    if (this.yearForm.invalid || this.saving()) return;
    const value = this.yearForm.getRawValue();
    this.runAction('year', this.academics.createYear({
      name: value.name.trim(), startDate: value.startDate, endDate: value.endDate,
    }), (year) => {
      this.years.update((items) => [year, ...items]);
      this.selectedYearId.set(year.id);
      this.showYearForm.set(false);
      this.yearForm.reset({ name: '', startDate: '', endDate: '' });
      this.loadSemesters(year.id);
      this.actionNotice.set('Academic year added. Set up a semester to begin.');
    });
  }

  protected createSemester(): void {
    const yearId = this.selectedYearId();
    this.semesterForm.markAllAsTouched();
    if (!yearId || this.semesterForm.invalid || this.saving()) return;
    const value = this.semesterForm.getRawValue();
    this.runAction('semester', this.academics.createSemester(yearId, {
      name: value.name.trim(), startDate: value.startDate, endDate: value.endDate,
    }), (semester) => {
      this.semesters.update((items) => [...items, semester].sort((a, b) => a.startDate.localeCompare(b.startDate)));
      this.showSemesterForm.set(false);
      this.semesterForm.reset({ name: '', startDate: '', endDate: '' });
      this.selectSemester(semester.id);
      this.actionNotice.set('Semester added to your academic year.');
    });
  }

  protected createSubject(): void {
    const semesterId = this.selectedSemesterId();
    this.subjectForm.markAllAsTouched();
    if (!semesterId || this.subjectForm.invalid || this.saving()) return;
    const value = this.subjectForm.getRawValue();
    this.runAction('subject', this.academics.createSubject(semesterId, {
      name: value.name.trim(), code: value.code.trim() || null, color: value.color,
    }), (subject) => {
      this.subjects.update((items) => [...items, subject].sort((a, b) => a.name.localeCompare(b.name)));
      this.showSubjectForm.set(false);
      this.subjectForm.reset({ name: '', code: '', color: '#9878FF' });
      this.selectSubject(subject);
      this.actionNotice.set('Subject added to this semester.');
    });
  }

  protected createTopic(): void {
    const subject = this.selectedSubject();
    this.topicForm.markAllAsTouched();
    if (!subject || this.topicForm.invalid || this.saving()) return;
    const title = this.topicForm.controls.title.value.trim();
    this.runAction('topic', this.academics.createTopic(subject.semesterSubjectId, title), (topic) => {
      this.selectedSubject.update((current) => current
        ? { ...current, syllabusTopics: [...current.syllabusTopics, topic] }
        : current);
      this.showTopicForm.set(false);
      this.topicForm.reset({ title: '' });
      this.actionNotice.set('Syllabus topic added.');
    });
  }

  protected toggleTopic(topicId: string, completed: boolean): void {
    if (this.saving()) return;
    this.actionError.set(null);
    this.actionNotice.set(null);
    this.saving.set('topic');
    this.academics.updateTopic(topicId, completed)
      .pipe(finalize(() => this.saving.set(null)))
      .subscribe({
        next: (updated) => this.selectedSubject.update((subject) => subject
          ? { ...subject, syllabusTopics: subject.syllabusTopics.map((topic) => topic.id === updated.id ? updated : topic) }
          : subject),
        error: (error: HttpErrorResponse) => this.actionError.set(this.describeError(error)),
      });
  }

  protected createMaterial(): void {
    const subject = this.selectedSubject();
    this.materialForm.markAllAsTouched();
    if (!subject || this.materialForm.invalid || this.saving()) return;
    const value = this.materialForm.getRawValue();
    this.runAction('material', this.academics.createMaterial(subject.semesterSubjectId, {
      title: value.title.trim(), url: value.url.trim(), resourceType: value.resourceType,
    }), (material) => {
      this.selectedSubject.update((current) => current
        ? { ...current, materials: [material, ...current.materials] }
        : current);
      this.showMaterialForm.set(false);
      this.materialForm.reset({ title: '', url: '', resourceType: 'NOTES' });
      this.actionNotice.set('Material link saved.');
    });
  }

  protected signOut(): void {
    this.auth.signOut();
    void this.router.navigateByUrl('/login');
  }

  protected resourceLabel(type: MaterialType): string {
    return this.materialTypes.find((item) => item.value === type)?.label ?? 'Resource';
  }

  private loadSemesters(yearId: string): void {
    this.isLoading.set(true);
    this.academics.getSemesters(yearId).subscribe({
      next: (semesters) => {
        this.semesters.set(semesters);
        const currentId = this.selectedSemesterId();
        const semesterId = semesters.some((semester) => semester.id === currentId)
          ? currentId
          : (semesters[0]?.id ?? null);
        this.selectedSemesterId.set(semesterId);
        if (semesterId) {
          this.loadSubjects(semesterId);
        } else {
          this.subjects.set([]);
          this.selectedSubject.set(null);
          this.isLoading.set(false);
        }
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading.set(false);
        this.pageError.set(this.describeError(error));
      },
    });
  }

  private loadSubjects(semesterId: string): void {
    this.isLoading.set(true);
    this.academics.getSubjects(semesterId).subscribe({
      next: (subjects) => {
        this.subjects.set(subjects);
        const currentId = this.selectedSubject()?.semesterSubjectId;
        const selected = subjects.find((subject) => subject.semesterSubjectId === currentId) ?? subjects[0] ?? null;
        if (selected) {
          this.loadSubject(selected.semesterSubjectId);
        } else {
          this.selectedSubject.set(null);
          this.isLoading.set(false);
        }
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading.set(false);
        this.pageError.set(this.describeError(error));
      },
    });
  }

  private loadSubject(semesterSubjectId: string): void {
    this.isLoading.set(true);
    this.academics.getSubject(semesterSubjectId).subscribe({
      next: (subject) => {
        this.selectedSubject.set(subject);
        this.isLoading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading.set(false);
        this.pageError.set(this.describeError(error));
      },
    });
  }

  private clearSelection(): void {
    this.semesters.set([]);
    this.subjects.set([]);
    this.selectedYearId.set(null);
    this.selectedSemesterId.set(null);
    this.selectedSubject.set(null);
  }

  private runAction<T>(
    action: AcademicAction,
    request: Observable<T>,
    onSuccess: (result: T) => void,
  ): void {
    this.actionError.set(null);
    this.actionNotice.set(null);
    this.saving.set(action);
    request.pipe(finalize(() => this.saving.set(null))).subscribe({
      next: onSuccess,
      error: (error: HttpErrorResponse) => this.actionError.set(this.describeError(error)),
    });
  }

  private describeError(error: HttpErrorResponse): string {
    const response = error.error as { detail?: string; message?: string } | null;
    if (response?.detail) return response.detail;
    if (response?.message) return response.message;
    if (error.status === 0) return 'The StudyQuest API is unavailable. Check the server and database, then retry.';
    return 'That action could not be completed. Please try again.';
  }

}
