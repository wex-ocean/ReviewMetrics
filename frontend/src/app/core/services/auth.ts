import { Injectable, computed, signal } from '@angular/core';
import { Observable, of, throwError } from 'rxjs';
import { delay } from 'rxjs/operators';
import { AuthResponse, User } from '../../shared/models/auth.model';

interface StoredSession {
  user: User;
  token: string;
}

interface MockUserRecord {
  id: string;
  name: string;
  email: string;
  passwordHash: string;
}

const STORAGE_KEY = 'reviewmetrics_auth_session';

// NOTE: This mock session and sessionStorage persistence will be replaced by
// the real backend and httpOnly cookie authentication later.
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly inMemoryUsers: MockUserRecord[] = [
    {
      id: 'mock-user-1',
      name: 'Avishek Sharma',
      email: 'user@example.com',
      passwordHash: 'Password123',
    },
  ];

  readonly user = signal<User | null>(null);
  readonly token = signal<string | null>(null);
  readonly isLoggedIn = computed(() => !!this.user() && !!this.token());

  constructor() {
    this.restoreSession();
  }

  login(emailOrReq: string, passwordArg?: string): Observable<AuthResponse> {
    const email = emailOrReq.trim().toLowerCase();
    const password = passwordArg ?? '';

    const existing = this.inMemoryUsers.find(
      (u) => u.email.toLowerCase() === email && u.passwordHash === password
    );

    if (!existing) {
      // Generic error so email existence is not revealed
      return throwError(() => new Error('Invalid email or password.'));
    }

    const authUser: User = {
      id: existing.id,
      name: existing.name,
      email: existing.email,
    };
    const fakeToken = this.createFakeJwt(authUser);

    this.user.set(authUser);
    this.token.set(fakeToken);
    this.persistSession({ user: authUser, token: fakeToken });

    return of({ token: fakeToken, user: authUser }).pipe(delay(400));
  }

  register(name: string, email: string, password: string): Observable<AuthResponse> {
    const cleanEmail = email.trim().toLowerCase();
    const cleanName = name.trim();

    const existing = this.inMemoryUsers.find(
      (u) => u.email.toLowerCase() === cleanEmail
    );

    if (existing) {
      return throwError(() => new Error('An account with this email already exists.'));
    }

    const newUserRecord: MockUserRecord = {
      id: `mock-user-${Date.now()}`,
      name: cleanName,
      email: cleanEmail,
      passwordHash: password,
    };

    this.inMemoryUsers.push(newUserRecord);

    const authUser: User = {
      id: newUserRecord.id,
      name: newUserRecord.name,
      email: newUserRecord.email,
    };
    const fakeToken = this.createFakeJwt(authUser);

    this.user.set(authUser);
    this.token.set(fakeToken);
    this.persistSession({ user: authUser, token: fakeToken });

    return of({ token: fakeToken, user: authUser }).pipe(delay(400));
  }

  logout(): void {
    this.user.set(null);
    this.token.set(null);
    this.clearSession();
  }

  private createFakeJwt(user: User): string {
    const header = btoa(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
    const payload = btoa(
      JSON.stringify({
        sub: user.id,
        name: user.name,
        email: user.email,
        iat: Math.floor(Date.now() / 1000),
        exp: Math.floor(Date.now() / 1000) + 86400,
      })
    );
    const signature = 'mock_signature_' + Math.random().toString(36).substring(2);
    return `${header}.${payload}.${signature}`;
  }

  private restoreSession(): void {
    try {
      if (typeof window !== 'undefined' && window.sessionStorage) {
        const raw = window.sessionStorage.getItem(STORAGE_KEY);
        if (raw) {
          const parsed: unknown = JSON.parse(raw);
          if (this.isValidSession(parsed)) {
            this.user.set(parsed.user);
            this.token.set(parsed.token);
          }
        }
      }
    } catch {
      // In case storage is inaccessible or corrupted, fall back to logged-out state
      this.clearSession();
    }
  }

  private persistSession(session: StoredSession): void {
    try {
      if (typeof window !== 'undefined' && window.sessionStorage) {
        window.sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session));
      }
    } catch {
      // Silently fail if storage quota exceeded or disabled
    }
  }

  private clearSession(): void {
    try {
      if (typeof window !== 'undefined' && window.sessionStorage) {
        window.sessionStorage.removeItem(STORAGE_KEY);
      }
    } catch {
      // Silently fail
    }
  }

  private isValidSession(obj: unknown): obj is StoredSession {
    if (!obj || typeof obj !== 'object') return false;
    const s = obj as Record<string, unknown>;
    const u = s['user'] as Record<string, unknown> | undefined;
    return (
      typeof s['token'] === 'string' &&
      !!u &&
      typeof u['id'] === 'string' &&
      typeof u['name'] === 'string' &&
      typeof u['email'] === 'string'
    );
  }
}
