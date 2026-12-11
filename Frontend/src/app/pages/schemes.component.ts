import { Component, OnInit } from '@angular/core';
import { ApiService } from '../services/api.service';
import { Scheme } from '../models';
import { extractApiError } from '../utils/error.util';

@Component({
  selector: 'app-schemes',
  template: `
<section class="page-heading">
  <div>
    <div class="eyebrow">SCHEME DIRECTORY</div>
    <h1>Government schemes</h1>
    <p class="muted">Browse schemes currently available in the SchemeSaathi database.</p>
  </div>
  <span class="count-pill" *ngIf="!loading">{{ schemes.length }} schemes</span>
</section>
<div *ngIf="loading" class="loading-state">Loading schemes…</div>
<div *ngIf="error" class="notice notice-error">{{ error }}</div>
<div class="scheme-grid" *ngIf="!loading && schemes.length">
  <article class="scheme-card" *ngFor="let s of schemes">
    <div class="scheme-card-top">
      <span class="scheme-label">GOVERNMENT SCHEME</span>
      <span class="scheme-id">#{{ s.id }}</span>
    </div>
    <h2>{{ s.name }}</h2>
    <p class="scheme-description">{{ s.description || 'No description has been provided for this scheme.' }}</p>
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
  <div class="empty-icon">▤</div>
  <h3>No schemes have been added yet</h3>
  <p>New schemes will appear here when they are added by an administrator.</p>
</div>`
})
export class SchemesComponent implements OnInit {
  schemes: Scheme[] = [];
  loading = true;
  error = '';

  constructor(private api: ApiService) {}

  ngOnInit(): void {
    this.api.getSchemes().subscribe({
      next: x => {
        this.schemes = x;
        this.loading = false;
      },
      error: e => {
        this.loading = false;
        this.error = e.status === 401
          ? 'Please sign in again to view schemes.'
          : extractApiError(e, 'Unable to load schemes from the backend.');
      }
    });
  }

  money(v: number | null | undefined): string {
    return v == null ? 'No limit' : '₹' + Number(v).toLocaleString('en-IN');
  }

  range(a: number | null | undefined, b: number | null | undefined): string {
    return a == null && b == null ? 'All ages' : `${a ?? '—'} to ${b ?? '—'} years`;
  }
}
