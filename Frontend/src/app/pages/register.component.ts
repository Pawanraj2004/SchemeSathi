import { Component } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { AuthPayload } from '../models';
import { extractApiError } from '../utils/error.util';

@Component({
  selector: 'app-register',
  template: `
<section class="auth-layout">
  <div class="auth-aside">
    <div class="eyebrow">GET STARTED</div>
    <h1>A simpler way to explore public benefits.</h1>
    <p>Create an account to keep your profile and eligibility results in one place.</p>
    <div class="notice notice-soft">Your account is created with the standard USER role. Administrator access is assigned separately by the backend.</div>
  </div>
  <div class="auth-card">
    <div class="eyebrow">CREATE ACCOUNT</div>
    <h2>Join SchemeSaathi</h2>
    <p class="muted">It takes only a minute to get started.</p>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <label>Full name<input formControlName="name" placeholder="Your full name"></label>
      <label>Email address<input type="email" formControlName="email" placeholder="you@example.com"></label>
      <label>Password<input type="password" formControlName="password" placeholder="At least 8 characters"></label>
      <p class="hint">Use at least 8 characters.</p>
      <p class="error" *ngIf="error">{{ error }}</p>
      <button class="btn btn-primary btn-block" [disabled]="form.invalid || loading">{{ loading ? 'Creating account…' : 'Create account' }}</button>
    </form>
    <p class="auth-switch">Already registered? <a routerLink="/login">Sign in</a></p>
  </div>
</section>`
})
export class RegisterComponent {
  loading = false;
  error = '';
  form;

  constructor(private fb: FormBuilder, private auth: AuthService, private router: Router) {
    this.form = this.fb.group({
      name: ['', [Validators.required, Validators.maxLength(100)]],
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]]
    });
  }

  submit(): void {
    if (this.form.invalid) return;
    this.loading = true;
    this.error = '';
    this.auth.register(this.form.getRawValue() as AuthPayload).subscribe({
      next: () =>
        this.auth.loadCurrentUser().subscribe({
          next: () => this.router.navigate(['/dashboard']),
          error: e => {
            this.loading = false;
            this.error = extractApiError(e, 'Account created, but profile could not be loaded. Please sign in.');
            this.auth.logout();
          }
        }),
      error: e => {
        this.loading = false;
        this.error = extractApiError(e, 'Registration failed. This email may already be registered.');
      }
    });
  }
}
