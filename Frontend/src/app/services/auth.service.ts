import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthPayload, CurrentUser } from '../models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly base = environment.apiBaseUrl;
  private readonly userSubject = new BehaviorSubject<CurrentUser | null>(null);
  readonly user$ = this.userSubject.asObservable();
  constructor(private http: HttpClient) {}
  get token(): string | null { return localStorage.getItem('scheme_token'); }
  get currentUser(): CurrentUser | null { return this.userSubject.value; }
  get isLoggedIn(): boolean { return !!this.token; }
  login(payload: AuthPayload): Observable<string> {
    return this.http.post(`${this.base}/auth/login`, payload, { responseType: 'text' }).pipe(tap(token => this.saveToken(token)));
  }
  register(payload: AuthPayload): Observable<string> {
    return this.http.post(`${this.base}/auth/register`, payload, { responseType: 'text' }).pipe(tap(token => this.saveToken(token)));
  }
  loadCurrentUser(): Observable<CurrentUser> {
    return this.http.get<CurrentUser>(`${this.base}/user/me`).pipe(tap(user => this.userSubject.next(user)));
  }
  setUser(user: CurrentUser): void { this.userSubject.next(user); }
  logout(): void { localStorage.removeItem('scheme_token'); this.userSubject.next(null); }
  private saveToken(token: string): void {
    const clean = token.trim().replace(/^"|"$/g, '');
    localStorage.setItem('scheme_token', clean);
  }
}
