import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { ChangePasswordRequest, LoginRequest, LoginResponse } from '../models/models';

const STORAGE_KEY = 'ltp_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/auth';

  // ── Who is signed in (role and flags only, never a password) ─
  private userSignal = signal<LoginResponse | null>(this.loadUser());

  readonly user = this.userSignal.asReadonly();
  readonly isLoggedIn = computed(() => this.userSignal() !== null);
  readonly role = computed(() => this.userSignal()?.role ?? null);

  // ── Login ─────────────────────────────────────────
  login(request: LoginRequest): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${this.baseUrl}/login`, request)
      .pipe(tap((user) => this.setUser(user)));
  }

  // ── Change Password ───────────────────────────────
  changePassword(request: ChangePasswordRequest): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/change-password`, request).pipe(
      tap(() => {
        const current = this.userSignal();
        if (current) {
          this.setUser({ ...current, mustChangePassword: false });
        }
      })
    );
  }

  // ── Logout ────────────────────────────────────────
  logout(): Observable<void> {
    return this.http
      .post<void>(`${this.baseUrl}/logout`, {})
      .pipe(tap(() => this.clearUser()));
  }

  // ── Forget the user locally (used on logout and on 401) ─
  clearUser(): void {
    sessionStorage.removeItem(STORAGE_KEY);
    this.userSignal.set(null);
  }

  private setUser(user: LoginResponse): void {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(user));
    this.userSignal.set(user);
  }

  private loadUser(): LoginResponse | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as LoginResponse) : null;
    } catch {
      return null;
    }
  }
}