import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthResponse, AuthUser, LoginPayload, RegisterPayload } from '../models/auth';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly tokenKey = 'cinemamanager.access-token';
  private readonly userKey = 'cinemamanager.user';
  readonly user = signal<AuthUser | null>(this.readUser());

  constructor(private readonly http: HttpClient, private readonly router: Router) { }

  token(): string | null { return sessionStorage.getItem(this.tokenKey); }
  login(payload: LoginPayload): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${environment.apiUrl}/auth/login`, payload).pipe(tap((result) => this.save(result)));
  }
  register(payload: RegisterPayload): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${environment.apiUrl}/auth/register`, payload).pipe(tap((result) => this.save(result)));
  }
  logout(): void {
    sessionStorage.removeItem(this.tokenKey);
    sessionStorage.removeItem(this.userKey);
    this.user.set(null);
    void this.router.navigate(['/login']);
  }
  clearSession(): void {
    sessionStorage.removeItem(this.tokenKey);
    sessionStorage.removeItem(this.userKey);
    this.user.set(null);
  }
  private save(result: AuthResponse): void {
    sessionStorage.setItem(this.tokenKey, result.token);
    sessionStorage.setItem(this.userKey, JSON.stringify(result.user));
    this.user.set(result.user);
  }
  private readUser(): AuthUser | null {
    try {
      const raw = sessionStorage.getItem(this.userKey);
      return raw ? JSON.parse(raw) as AuthUser : null;
    } catch { return null; }
  }
}
