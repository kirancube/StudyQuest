import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { API_BASE_URL } from './api-base-url';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';
import { DashboardService } from './dashboard.service';

describe('AuthService', () => {
  let http: HttpTestingController;
  let auth: AuthService;

  beforeEach(() => {
    window.sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => {
    http.verify();
    auth.signOut();
  });

  it('stores the signed-in session and sends its bearer token to the dashboard API', () => {
    const accessToken = crypto.randomUUID();
    const email = `student-${crypto.randomUUID()}@example.test`;
    const password = `${crypto.randomUUID()}-Q7`;
    auth.register('Rin Vale', email, password).subscribe();

    const registerRequest = http.expectOne(`${API_BASE_URL}/auth/register`);
    expect(registerRequest.request.method).toBe('POST');
    expect(registerRequest.request.body.email).toBe(email);
    registerRequest.flush({ accessToken, expiresInSeconds: 900, displayName: 'Rin Vale' });

    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.session()?.displayName).toBe('Rin Vale');

    TestBed.inject(DashboardService).getDashboard().subscribe();
    const dashboardRequest = http.expectOne(`${API_BASE_URL}/dashboard`);
    expect(dashboardRequest.request.headers.get('Authorization')).toBe(`Bearer ${accessToken}`);
    dashboardRequest.flush({
      displayName: 'Rin Vale',
      level: 1,
      totalXp: 0,
      xpIntoLevel: 0,
      xpToNextLevel: 300,
      progressPercent: 0,
      activeQuests: 0,
      completedQuests: 0,
      recentQuests: [],
    });
  });
});
