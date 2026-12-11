import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { EligibleScheme, Scheme, SchemeRule, SchemeRulePayload, UserProfile } from '../models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly base = environment.apiBaseUrl;
  constructor(private http: HttpClient) {}
  getProfile(): Observable<UserProfile> { return this.http.get<UserProfile>(`${this.base}/profile/me`); }
  saveProfile(profile: UserProfile): Observable<UserProfile> { return this.http.post<UserProfile>(`${this.base}/profile`, profile); }
  getSchemes(): Observable<Scheme[]> { return this.http.get<Scheme[]>(`${this.base}/schemes`); }
  getEligibleSchemes(): Observable<EligibleScheme[]> { return this.http.get<EligibleScheme[]>(`${this.base}/schemes/eligible`); }
  createScheme(scheme: Partial<Scheme>): Observable<Scheme> { return this.http.post<Scheme>(`${this.base}/schemes`, scheme); }
  deleteScheme(schemeId: number): Observable<void> { return this.http.delete<void>(`${this.base}/schemes/${schemeId}`); }
  getSchemeRules(schemeId: number): Observable<SchemeRule[]> { return this.http.get<SchemeRule[]>(`${this.base}/schemes/${schemeId}/rules`); }
  addRule(schemeId: number, rule: SchemeRulePayload): Observable<SchemeRule> { return this.http.post<SchemeRule>(`${this.base}/schemes/${schemeId}/rules`, rule); }
  deleteRule(schemeId: number, ruleId: number): Observable<void> { return this.http.delete<void>(`${this.base}/schemes/${schemeId}/rules/${ruleId}`); }
}
