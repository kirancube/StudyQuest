import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize, forkJoin, Observable } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import {
  AcademicSubject,
  CalendarEvent,
  CalendarEventType,
  StudyTask,
  TimetableEntry,
  Weekday,
} from '../../core/api.types';
import { ProductivityService } from '../../core/productivity.service';

type ProductivityAction = 'class' | 'event' | 'task';

interface ReminderItem {
  id: string;
  title: string;
  reminderAt: string;
  kind: 'EVENT' | 'TASK';
}

const WEEKDAYS: Weekday[] = [
  'MONDAY',
  'TUESDAY',
  'WEDNESDAY',
  'THURSDAY',
  'FRIDAY',
  'SATURDAY',
  'SUNDAY',
];

@Component({
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  selector: 'app-productivity-page',
  styleUrl: './productivity-page.scss',
  templateUrl: './productivity-page.html',
})
export class ProductivityPage implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly productivity = inject(ProductivityService);
  private readonly router = inject(Router);

  protected readonly weekStart = signal(this.mondayOf(new Date()));
  protected readonly timetableEntries = signal<TimetableEntry[]>([]);
  protected readonly calendarEvents = signal<CalendarEvent[]>([]);
  protected readonly tasks = signal<StudyTask[]>([]);
  protected readonly subjects = signal<AcademicSubject[]>([]);
  protected readonly isLoading = signal(true);
  protected readonly saving = signal<ProductivityAction | null>(null);
  protected readonly savingTaskId = signal<string | null>(null);
  protected readonly pageError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly actionNotice = signal<string | null>(null);
  protected readonly showClassForm = signal(false);
  protected readonly showEventForm = signal(false);
  protected readonly showTaskForm = signal(false);
  protected readonly displayName = computed(() => this.auth.session()?.displayName ?? 'Adventurer');
  protected readonly initials = computed(() =>
    this.displayName()
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((part) => part[0]?.toUpperCase() ?? '')
      .join(''),
  );
  protected readonly weekDays = computed(() => {
    const monday = this.weekStart();
    return Array.from({ length: 7 }, (_, offset) => {
      const day = new Date(monday);
      day.setDate(monday.getDate() + offset);
      return day;
    });
  });
  protected readonly weekRangeLabel = computed(() => {
    const days = this.weekDays();
    const formatter = new Intl.DateTimeFormat(undefined, {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
    });
    return `${formatter.format(days[0])} — ${formatter.format(days[6])}`;
  });
  protected readonly openTaskCount = computed(
    () => this.tasks().filter((task) => task.status === 'OPEN').length,
  );
  protected readonly reminders = computed<ReminderItem[]>(() => {
    const { from, to } = this.weekBounds();
    const start = new Date(from).getTime();
    const end = new Date(to).getTime();
    const eventReminders = this.calendarEvents()
      .filter(
        (event) =>
          event.reminderAt &&
          new Date(event.reminderAt).getTime() >= start &&
          new Date(event.reminderAt).getTime() < end,
      )
      .map((event) => ({
        id: event.id,
        title: event.title,
        reminderAt: event.reminderAt as string,
        kind: 'EVENT' as const,
      }));
    const taskReminders = this.tasks()
      .filter(
        (task) =>
          task.status === 'OPEN' &&
          task.reminderAt &&
          new Date(task.reminderAt).getTime() >= start &&
          new Date(task.reminderAt).getTime() < end,
      )
      .map((task) => ({
        id: task.id,
        title: task.title,
        reminderAt: task.reminderAt as string,
        kind: 'TASK' as const,
      }));
    return [...eventReminders, ...taskReminders].sort((a, b) =>
      a.reminderAt.localeCompare(b.reminderAt),
    );
  });
  protected readonly eventTypes: { value: CalendarEventType; label: string }[] = [
    { value: 'EXAM', label: 'Exam' },
    { value: 'ASSIGNMENT', label: 'Assignment deadline' },
    { value: 'PROJECT', label: 'Project milestone' },
    { value: 'STUDY_SESSION', label: 'Study session' },
    { value: 'OTHER', label: 'Other event' },
  ];
  protected readonly weekdays: { value: Weekday; label: string }[] = [
    { value: 'MONDAY', label: 'Monday' },
    { value: 'TUESDAY', label: 'Tuesday' },
    { value: 'WEDNESDAY', label: 'Wednesday' },
    { value: 'THURSDAY', label: 'Thursday' },
    { value: 'FRIDAY', label: 'Friday' },
    { value: 'SATURDAY', label: 'Saturday' },
    { value: 'SUNDAY', label: 'Sunday' },
  ];

  protected readonly classForm = new FormGroup({
    title: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(120)],
    }),
    location: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(120)] }),
    semesterSubjectId: new FormControl('', { nonNullable: true }),
    dayOfWeek: new FormControl<Weekday>('MONDAY', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    startTime: new FormControl('09:00', { nonNullable: true, validators: [Validators.required] }),
    endTime: new FormControl('10:00', { nonNullable: true, validators: [Validators.required] }),
    activeFrom: new FormControl(this.dateKey(this.weekStart()), {
      nonNullable: true,
      validators: [Validators.required],
    }),
    activeUntil: new FormControl(this.dateKey(this.addDays(this.weekStart(), 120)), {
      nonNullable: true,
      validators: [Validators.required],
    }),
  });
  protected readonly eventForm = new FormGroup({
    title: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(140)],
    }),
    details: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(2000)] }),
    eventType: new FormControl<CalendarEventType>('EXAM', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    semesterSubjectId: new FormControl('', { nonNullable: true }),
    startsAt: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    endsAt: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    reminderAt: new FormControl('', { nonNullable: true }),
  });
  protected readonly taskForm = new FormGroup({
    title: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(140)],
    }),
    details: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(2000)] }),
    semesterSubjectId: new FormControl('', { nonNullable: true }),
    dueAt: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    reminderAt: new FormControl('', { nonNullable: true }),
  });

  ngOnInit(): void {
    this.loadPage();
  }

  protected loadPage(): void {
    this.isLoading.set(true);
    this.pageError.set(null);
    const bounds = this.weekBounds();
    const weekStart = this.dateKey(this.weekStart());
    const weekThrough = this.dateKey(this.addDays(this.weekStart(), 6));
    forkJoin({
      subjects: this.productivity.getSubjectOptions(),
      timetable: this.productivity.getTimetable(weekStart, weekThrough),
      events: this.productivity.getCalendarEvents(bounds.from, bounds.to),
      tasks: this.productivity.getTasks(),
    }).subscribe({
      next: ({ subjects, timetable, events, tasks }) => {
        this.subjects.set(subjects);
        this.timetableEntries.set(timetable);
        this.calendarEvents.set(events);
        this.tasks.set(tasks);
        this.isLoading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading.set(false);
        this.pageError.set(this.describeError(error));
      },
    });
  }

  protected shiftWeek(offset: number): void {
    this.weekStart.set(this.addDays(this.weekStart(), offset * 7));
    this.loadWeek();
  }

  protected goToCurrentWeek(): void {
    this.weekStart.set(this.mondayOf(new Date()));
    this.loadWeek();
  }

  protected loadWeek(): void {
    this.isLoading.set(true);
    this.pageError.set(null);
    const bounds = this.weekBounds();
    const weekStart = this.dateKey(this.weekStart());
    const weekThrough = this.dateKey(this.addDays(this.weekStart(), 6));
    forkJoin({
      timetable: this.productivity.getTimetable(weekStart, weekThrough),
      events: this.productivity.getCalendarEvents(bounds.from, bounds.to),
      tasks: this.productivity.getTasks(),
    }).subscribe({
      next: ({ timetable, events, tasks }) => {
        this.timetableEntries.set(timetable);
        this.calendarEvents.set(events);
        this.tasks.set(tasks);
        this.isLoading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading.set(false);
        this.pageError.set(this.describeError(error));
      },
    });
  }

  protected entriesForDay(day: Date): TimetableEntry[] {
    const key = this.dateKey(day);
    const weekday = WEEKDAYS[(day.getDay() + 6) % 7];
    return this.timetableEntries()
      .filter(
        (entry) =>
          entry.dayOfWeek === weekday && entry.activeFrom <= key && entry.activeUntil >= key,
      )
      .sort((a, b) => a.startTime.localeCompare(b.startTime));
  }

  protected eventsForDay(day: Date): CalendarEvent[] {
    const start = new Date(day.getFullYear(), day.getMonth(), day.getDate()).getTime();
    const end = new Date(day.getFullYear(), day.getMonth(), day.getDate() + 1).getTime();
    return this.calendarEvents().filter(
      (event) =>
        new Date(event.startsAt).getTime() < end && new Date(event.endsAt).getTime() > start,
    );
  }

  protected tasksForDay(day: Date): StudyTask[] {
    const key = this.dateKey(day);
    return this.tasks().filter((task) => this.dateKey(new Date(task.dueAt)) === key);
  }

  protected subjectName(semesterSubjectId: string | null): string {
    if (!semesterSubjectId) return 'General';
    return (
      this.subjects().find((subject) => subject.semesterSubjectId === semesterSubjectId)?.name ??
      'Subject'
    );
  }

  protected subjectColor(semesterSubjectId: string | null): string {
    return (
      this.subjects().find((subject) => subject.semesterSubjectId === semesterSubjectId)?.color ??
      '#78D9E8'
    );
  }

  protected eventTypeLabel(type: CalendarEventType): string {
    return this.eventTypes.find((eventType) => eventType.value === type)?.label ?? 'Event';
  }

  protected formatTime(value: string): string {
    return value.slice(0, 5);
  }

  protected isToday(day: Date): boolean {
    return this.dateKey(day) === this.dateKey(new Date());
  }

  protected createClass(): void {
    this.classForm.markAllAsTouched();
    if (this.classForm.invalid || this.saving()) return;
    const value = this.classForm.getRawValue();
    this.runAction(
      'class',
      this.productivity.createTimetableEntry({
        title: value.title.trim(),
        location: value.location.trim() || null,
        semesterSubjectId: value.semesterSubjectId || null,
        dayOfWeek: value.dayOfWeek,
        startTime: value.startTime,
        endTime: value.endTime,
        activeFrom: value.activeFrom,
        activeUntil: value.activeUntil,
      }),
      (entry) => {
        this.timetableEntries.update((items) => [...items, entry]);
        this.showClassForm.set(false);
        this.classForm.reset({
          title: '',
          location: '',
          semesterSubjectId: '',
          dayOfWeek: 'MONDAY',
          startTime: '09:00',
          endTime: '10:00',
          activeFrom: this.dateKey(this.weekStart()),
          activeUntil: this.dateKey(this.addDays(this.weekStart(), 120)),
        });
        this.actionNotice.set('Weekly class added to your timetable.');
      },
    );
  }

  protected createEvent(): void {
    this.eventForm.markAllAsTouched();
    if (this.eventForm.invalid || this.saving()) return;
    const value = this.eventForm.getRawValue();
    this.runAction(
      'event',
      this.productivity.createCalendarEvent({
        title: value.title.trim(),
        details: value.details.trim() || null,
        eventType: value.eventType,
        semesterSubjectId: value.semesterSubjectId || null,
        startsAt: this.localDateTimeToIso(value.startsAt),
        endsAt: this.localDateTimeToIso(value.endsAt),
        reminderAt: value.reminderAt ? this.localDateTimeToIso(value.reminderAt) : null,
      }),
      (event) => {
        this.calendarEvents.update((items) =>
          [...items, event].sort((a, b) => a.startsAt.localeCompare(b.startsAt)),
        );
        this.showEventForm.set(false);
        this.eventForm.reset({
          title: '',
          details: '',
          eventType: 'EXAM',
          semesterSubjectId: '',
          startsAt: '',
          endsAt: '',
          reminderAt: '',
        });
        this.actionNotice.set('Calendar event added.');
      },
    );
  }

  protected createTask(): void {
    this.taskForm.markAllAsTouched();
    if (this.taskForm.invalid || this.saving()) return;
    const value = this.taskForm.getRawValue();
    this.runAction(
      'task',
      this.productivity.createTask({
        title: value.title.trim(),
        details: value.details.trim() || null,
        semesterSubjectId: value.semesterSubjectId || null,
        dueAt: this.localDateTimeToIso(value.dueAt),
        reminderAt: value.reminderAt ? this.localDateTimeToIso(value.reminderAt) : null,
      }),
      (task) => {
        this.tasks.update((items) =>
          [...items, task].sort((a, b) => a.dueAt.localeCompare(b.dueAt)),
        );
        this.showTaskForm.set(false);
        this.taskForm.reset({
          title: '',
          details: '',
          semesterSubjectId: '',
          dueAt: '',
          reminderAt: '',
        });
        this.actionNotice.set('Task added to your study list.');
      },
    );
  }

  protected toggleTask(task: StudyTask, completed: boolean): void {
    if (this.savingTaskId()) return;
    this.actionError.set(null);
    this.actionNotice.set(null);
    this.savingTaskId.set(task.id);
    this.productivity
      .updateTask(task.id, completed)
      .pipe(finalize(() => this.savingTaskId.set(null)))
      .subscribe({
        next: (updated) =>
          this.tasks.update((items) =>
            items.map((item) => (item.id === updated.id ? updated : item)),
          ),
        error: (error: HttpErrorResponse) => this.actionError.set(this.describeError(error)),
      });
  }

  protected signOut(): void {
    this.auth.signOut();
    void this.router.navigateByUrl('/login');
  }

  private runAction<T>(
    action: ProductivityAction,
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

  private weekBounds(): { from: string; to: string } {
    const monday = this.weekStart();
    const nextMonday = this.addDays(monday, 7);
    return {
      from: new Date(monday.getFullYear(), monday.getMonth(), monday.getDate()).toISOString(),
      to: new Date(
        nextMonday.getFullYear(),
        nextMonday.getMonth(),
        nextMonday.getDate(),
      ).toISOString(),
    };
  }

  private mondayOf(value: Date): Date {
    const monday = new Date(value.getFullYear(), value.getMonth(), value.getDate());
    monday.setDate(monday.getDate() - ((monday.getDay() + 6) % 7));
    return monday;
  }

  private addDays(value: Date, days: number): Date {
    const next = new Date(value);
    next.setDate(next.getDate() + days);
    return next;
  }

  private dateKey(value: Date): string {
    const year = value.getFullYear();
    const month = String(value.getMonth() + 1).padStart(2, '0');
    const day = String(value.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  private localDateTimeToIso(value: string): string {
    return new Date(value).toISOString();
  }

  private describeError(error: HttpErrorResponse): string {
    const response = error.error as { detail?: string; message?: string } | null;
    if (response?.detail) return response.detail;
    if (response?.message) return response.message;
    if (error.status === 0)
      return 'The StudyQuest API is unavailable. Check the server and database, then retry.';
    return 'That action could not be completed. Please try again.';
  }
}
