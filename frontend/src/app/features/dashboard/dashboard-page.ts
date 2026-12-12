import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { CreateQuestRequest, Dashboard, Quest, QuestDifficulty } from '../../core/api.types';
import { DashboardService } from '../../core/dashboard.service';

@Component({
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  selector: 'app-dashboard-page',
  styleUrl: './dashboard-page.scss',
  templateUrl: './dashboard-page.html',
})
export class DashboardPage implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly dashboardService = inject(DashboardService);
  private readonly router = inject(Router);

  protected readonly dashboard = signal<Dashboard | null>(null);
  protected readonly isLoading = signal(true);
  protected readonly isSavingQuest = signal(false);
  protected readonly busyQuestId = signal<string | null>(null);
  protected readonly isQuestFormOpen = signal(false);
  protected readonly pageError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly rewardNotice = signal<string | null>(null);
  protected readonly today = new Date();
  protected readonly activeQuests = computed(() =>
    (this.dashboard()?.recentQuests ?? []).filter((quest) => quest.status === 'ACTIVE'),
  );
  protected readonly recentCompletedQuests = computed(() =>
    (this.dashboard()?.recentQuests ?? []).filter((quest) => quest.status === 'COMPLETED'),
  );
  protected readonly firstName = computed(() => {
    const name = this.dashboard()?.displayName ?? this.auth.session()?.displayName ?? 'Adventurer';
    return name.trim().split(/\s+/)[0] || 'Adventurer';
  });
  protected readonly initials = computed(() => {
    const name = this.dashboard()?.displayName ?? this.auth.session()?.displayName ?? 'SQ';
    return name
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((part) => part[0]?.toUpperCase() ?? '')
      .join('');
  });
  protected readonly questForm = new FormGroup({
    title: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(120)],
    }),
    subject: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(80)],
    }),
    difficulty: new FormControl<QuestDifficulty>('FOCUS', { nonNullable: true }),
  });

  ngOnInit(): void {
    this.loadDashboard();
  }

  protected loadDashboard(): void {
    this.pageError.set(null);
    if (!this.dashboard()) {
      this.isLoading.set(true);
    }
    this.dashboardService.getDashboard().subscribe({
      next: (dashboard) => {
        this.dashboard.set(dashboard);
        this.isLoading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading.set(false);
        this.pageError.set(this.describeError(error));
      },
    });
  }

  protected openQuestForm(): void {
    this.actionError.set(null);
    this.rewardNotice.set(null);
    this.isQuestFormOpen.set(true);
    this.questForm.reset({ title: '', subject: '', difficulty: 'FOCUS' });
  }

  protected closeQuestForm(): void {
    this.isQuestFormOpen.set(false);
    this.actionError.set(null);
    this.questForm.reset({ title: '', subject: '', difficulty: 'FOCUS' });
  }

  protected createQuest(): void {
    this.questForm.markAllAsTouched();
    if (this.questForm.invalid || this.isSavingQuest()) {
      return;
    }

    const values = this.questForm.getRawValue();
    const request: CreateQuestRequest = {
      title: values.title.trim(),
      subject: values.subject.trim(),
      difficulty: values.difficulty,
    };
    this.isSavingQuest.set(true);
    this.actionError.set(null);
    this.dashboardService.createQuest(request)
      .pipe(finalize(() => this.isSavingQuest.set(false)))
      .subscribe({
        next: () => {
          this.closeQuestForm();
          this.loadDashboard();
        },
        error: (error: HttpErrorResponse) => this.actionError.set(this.describeError(error)),
      });
  }

  protected completeQuest(quest: Quest): void {
    if (this.busyQuestId()) {
      return;
    }
    this.busyQuestId.set(quest.id);
    this.actionError.set(null);
    this.rewardNotice.set(null);
    this.dashboardService.completeQuest(quest.id)
      .pipe(finalize(() => this.busyQuestId.set(null)))
      .subscribe({
        next: (completedQuest) => {
          this.rewardNotice.set(`Quest complete · ${completedQuest.xpReward} XP added to your ledger.`);
          this.loadDashboard();
        },
        error: (error: HttpErrorResponse) => this.actionError.set(this.describeError(error)),
      });
  }

  protected signOut(): void {
    this.auth.signOut();
    void this.router.navigateByUrl('/login');
  }

  protected difficultyLabel(difficulty: QuestDifficulty): string {
    return difficulty === 'CHALLENGE' ? 'CHALLENGE' : 'FOCUS QUEST';
  }

  private describeError(error: HttpErrorResponse): string {
    const response = error.error as { detail?: string; message?: string } | null;
    if (response?.detail) {
      return response.detail;
    }
    if (response?.message) {
      return response.message;
    }
    if (error.status === 0) {
      return 'The StudyQuest API is unavailable. Check that the server and database are running, then retry.';
    }
    return 'That action could not be completed. Please try again.';
  }
}
