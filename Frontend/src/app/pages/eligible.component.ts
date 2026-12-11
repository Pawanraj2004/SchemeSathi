import { Component, OnInit } from '@angular/core';
import { ApiService } from '../services/api.service';
import { EligibleScheme } from '../models';
import { extractApiError } from '../utils/error.util';

@Component({
  selector: 'app-eligible',
  template: `
<section class="page-heading">
  <div>
    <div class="eyebrow">PERSONALISED RESULTS</div>
    <h1>My eligible schemes</h1>
    <p class="muted">Schemes matching your saved profile, ranked by the backend eligibility score.</p>
  </div>
  <button class="btn btn-outline" (click)="load()">↻ Refresh</button>
</section>
<div *ngIf="loading" class="loading-state">Evaluating your profile against available schemes…</div>
<div *ngIf="error" class="notice" [class.notice-error]="!profileMissing">
  <strong>{{ error }}</strong>
  <p *ngIf="profileMissing">Add your personal details before checking eligibility.</p>
  <a *ngIf="profileMissing" class="text-link" routerLink="/profile">Complete my profile →</a>
</div>
<div class="results-summary" *ngIf="!loading && !error">
  <div><strong>{{ schemes.length }}</strong><span>matching schemes</span></div>
  <p>Results are calculated using your profile and each scheme's configured criteria and additional rules.</p>
</div>
<div class="scheme-grid" *ngIf="!loading && !error && schemes.length">
  <article class="scheme-card eligible-card" *ngFor="let s of schemes">
    <div class="scheme-card-top">
      <span class="match-label">✓ ELIGIBLE MATCH</span>
      <span class="score"><strong>{{ s.score }}</strong><small>SCORE</small></span>
    </div>
    <h2>{{ s.name }}</h2>
    <p class="scheme-description">{{ s.description || 'No description has been provided for this scheme.' }}</p>
    <div class="score-track"><span [style.width.%]="scoreWidth(s.score)"></span></div>
    <div class="criteria">
      <div><small>INCOME RANGE</small><strong>{{ money(s.minIncome) }} – {{ money(s.maxIncome) }}</strong></div>
      <div><small>AGE RANGE</small><strong>{{ range(s.minAge, s.maxAge) }}</strong></div>
      <div><small>STATE</small><strong>{{ s.state || 'All states' }}</strong></div>
      <div><small>CASTE / CATEGORY</small><strong>{{ s.caste || 'All categories' }}</strong></div>
      <div class="full-criteria"><small>OCCUPATION</small><strong>{{ s.occupation || 'All occupations' }}</strong></div>
    </div>
  </article>
</div>
<div class="empty-state" *ngIf="!loading && !error && !schemes.length">
  <div class="empty-icon">⌕</div>
  <h3>No matching schemes found</h3>
  <p>Try reviewing your profile details. New schemes may also become available later.</p>
  <a class="btn btn-primary" routerLink="/profile">Review my profile</a>
</div>`
})
export class EligibleComponent implements OnInit {
  schemes: EligibleScheme[] = [];
  loading = true;
  error = '';
  profileMissing = false;

  constructor(private api: ApiService) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = '';
    this.profileMissing = false;
    this.api.getEligibleSchemes().subscribe({
      next: x => {
        this.schemes = x;
        this.loading = false;
      },
      error: e => {
        this.loading = false;
        this.profileMissing = e.status === 404;
        this.error = this.profileMissing
          ? 'Please complete your profile to see eligible schemes.'
          : e.status === 401
            ? 'Your session has expired. Please sign in again.'
            : extractApiError(e, 'Unable to calculate eligibility. Please try again.');
      }
    });
  }

  money(v: number | null | undefined): string {
    return v == null ? 'No limit' : '₹' + Number(v).toLocaleString('en-IN');
  }

  range(a: number | null | undefined, b: number | null | undefined): string {
    return a == null && b == null ? 'All ages' : `${a ?? '—'} to ${b ?? '—'} years`;
  }

  scoreWidth(score: number): number {
    return Math.max(0, Math.min(100, score));
  }
}
