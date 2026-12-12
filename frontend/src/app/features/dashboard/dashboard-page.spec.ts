import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { API_BASE_URL } from '../../core/api-base-url';
import { authInterceptor } from '../../core/auth.interceptor';
import { DashboardPage } from './dashboard-page';

describe('DashboardPage', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    window.sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [DashboardPage],
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    window.sessionStorage.clear();
  });

  it('shows the real empty state and opens the quest form', () => {
    const fixture = TestBed.createComponent(DashboardPage);
    fixture.detectChanges();

    http.expectOne(`${API_BASE_URL}/dashboard`).flush({
      displayName: 'Mira Anand',
      level: 1,
      totalXp: 0,
      xpIntoLevel: 0,
      xpToNextLevel: 300,
      progressPercent: 0,
      activeQuests: 0,
      completedQuests: 0,
      recentQuests: [],
    });
    fixture.detectChanges();

    const pageText = fixture.nativeElement.textContent as string;
    expect(pageText).toContain('Welcome back');
    expect(pageText).toContain('Mira.');
    expect(pageText).toContain('Your quest log is quiet.');

    const createButton = fixture.nativeElement.querySelector(
      '.empty-quests .primary-button',
    ) as HTMLButtonElement | null;
    expect(createButton).not.toBeNull();
    createButton?.click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('#quest-title')).toBeTruthy();
  });
});
