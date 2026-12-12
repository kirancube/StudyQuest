import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { tap } from 'rxjs';
import { API_BASE_URL } from './api-base-url';
import { AuthResponse, AuthSession } from './api.types';

const SESSION_KEY = 'studyquest.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  readonly session = signal<AuthSession | null>(this.readSession());
  readonly isAuthenticated = computed(() => this.session() !== null);

  register(displayName: string, email: string, password: string) {
    return this.http
      .post<AuthResponse>(`${API_BASE_URL}/auth/register`, { displayName, email, password })
      .pipe(tap((response) => this.storeSession(response)));
  }

  login(email: string, password: string) {
    return this.http
      .post<AuthResponse>(`${API_BASE_URL}/auth/login`, { email, password })
      .pipe(tap((response) => this.storeSession(response)));
  }

  signOut(): void {
    this.session.set(null);
    if (typeof window !== 'undefined') {
      window.sessionStorage.removeItem(SESSION_KEY);
    }
  }

  private storeSession(response: AuthResponse): void {
    const session: AuthSession = {
      accessToken: response.accessToken,
      displayName: response.displayName,
      expiresAt: Date.now() + response.expiresInSeconds * 1000,
    };
    this.session.set(session);
    if (typeof window !== 'undefined') {
      window.sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
    }
  }

  private readSession(): AuthSession | null {
    if (typeof window === 'undefined') {
      return null;
    }

    try {
      const stored = window.sessionStorage.getItem(SESSION_KEY);
      if (!stored) {
        return null;
      }
      const candidate = JSON.parse(stored) as Partial<AuthSession>;
      if (
        typeof candidate.accessToken !== 'string' ||
        typeof candidate.displayName !== 'string' ||
        typeof candidate.expiresAt !== 'number' ||
        candidate.expiresAt <= Date.now()
      ) {
        window.sessionStorage.removeItem(SESSION_KEY);
        return null;
      }
      return candidate as AuthSession;
    } catch {
      window.sessionStorage.removeItem(SESSION_KEY);
      return null;
    }
  }
}
