import { Component, OnDestroy, OnInit } from '@angular/core';
import { Subscription } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { ApiService } from '../services/api.service';
import { CurrentUser, UserProfile } from '../models';

@Component({
  selector: 'app-dashboard',
  template: `
<section class="page-heading">
  <div>
    <div class="eyebrow">PERSONAL DASHBOARD</div>
    <h1>Welcome{{ user ? ', ' + user.name.split(' ')[0] : '' }}.</h1>
    <p class="muted">Your starting point for discovering government support.</p>
  </div>
  <span class="role-pill">{{ user?.role || 'USER' }} ACCOUNT</span>
</section>
<div class="hero-panel">
  <div>
    <div class="eyebrow light">SCHEME DISCOVERY</div>
    <h2>Find schemes that match your profile.</h2>
    <p>Keep your details up to date, then check the eligibility engine for matching schemes.</p>
    <a class="btn btn-white" routerLink="/eligible">Check my eligibility <span>→</span></a>
  </div>
  <div class="hero-art">
    <div class="art-circle">₹</div>
    <div class="art-card">Profile <strong>{{ profile ? '✓ Details saved' : '• Complete your details' }}</strong></div>
  </div>
</div>
<div class="section-title">
  <div>
    <h2>Your workspace</h2>
    <p class="muted">Quick access to the main features.</p>
  </div>
</div>
<div class="feature-grid">
  <a class="feature-card" routerLink="/profile">
    <span class="feature-icon blue">◉</span>
    <h3>My profile</h3>
    <p>Enter age, income, caste, state and occupation.</p>
    <span class="card-link">Manage profile →</span>
  </a>
  <a class="feature-card" routerLink="/schemes">
    <span class="feature-icon gold">▤</span>
    <h3>All schemes</h3>
    <p>Browse schemes available in the system.</p>
    <span class="card-link">Explore schemes →</span>
  </a>
  <a class="feature-card" routerLink="/eligible">
    <span class="feature-icon green">✓</span>
    <h3>Eligible schemes</h3>
    <p>See the schemes that match your saved profile.</p>
    <span class="card-link">View matches →</span>
  </a>
  <a class="feature-card" *ngIf="user?.role === 'ADMIN'" routerLink="/admin">
    <span class="feature-icon violet">＋</span>
    <h3>Administration</h3>
    <p>Create schemes and configure additional rules.</p>
    <span class="card-link">Manage schemes →</span>
  </a>
</div>
<div class="profile-strip" *ngIf="profile; else noProfile">
  <div>
    <span class="status-dot"></span>
    <strong>Profile saved</strong>
    <p class="muted">{{ profile.age }} years · {{ profile.state }} · {{ profile.occupation }}</p>
  </div>
  <a routerLink="/profile" class="text-link">Update details →</a>
</div>
<ng-template #noProfile>
  <div class="notice">
    <strong>Complete your profile to get started.</strong>
    <p>Your eligibility results are based on the information you provide.</p>
    <a routerLink="/profile" class="text-link">Create my profile →</a>
  </div>
</ng-template>`
})
export class DashboardComponent implements OnInit, OnDestroy {
  user: CurrentUser | null = null;
  profile: UserProfile | null = null;
  private sub?: Subscription;

  constructor(private auth: AuthService, private api: ApiService) {}

  ngOnInit(): void {
    this.sub = this.auth.user$.subscribe(u => (this.user = u));
    this.api.getProfile().subscribe({
      next: p => (this.profile = p),
      error: () => (this.profile = null)
    });
  }

  ngOnDestroy(): void {
    this.sub?.unsubscribe();
  }
}
