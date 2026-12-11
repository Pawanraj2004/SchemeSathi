import { Component } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { AuthPayload } from '../models';
import { extractApiError } from '../utils/error.util';

@Component({
  selector: 'app-login',
  template: `
<section class="auth-layout">
  <div class="auth-aside">
    <div class="eyebrow">YOUR BENEFITS, SIMPLIFIED</div>
    <h1>Discover support that fits your life.</h1>
    <p>One profile. A clearer view of government schemes that may match your circumstances.</p>
    <div class="aside-stat"><strong>01</strong><span>Create your personal profile</span></div>
    <div class="aside-stat"><strong>02</strong><span>Check your scheme eligibility</span></div>
    <div class="aside-stat"><strong>03</strong><span>Explore matching opportunities</span></div>
  </div>
  <div class="auth-card">
    <div class="eyebrow">WELCOME BACK</div>
    <h2>Sign in to SchemeSaathi</h2>
    <p class="muted">Use your registered email and password.</p>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <label>Email address<input type="email" formControlName="email" placeholder="you@example.com"></label>
      <label>Password<input type="password" formControlName="password" placeholder="Enter your password"></label>
      <p class="error" *ngIf="error">{{ error }}</p>
      <button class="btn btn-primary btn-block" [disabled]="form.invalid || loading">{{ loading ? 'Signing in…' : 'Sign in' }}</button>
    </form>
    <p class="auth-switch">New here? <a routerLink="/register">Create an account</a></p>
  </div>
</section>`
})
export class LoginComponent {
  loading = false;
  error = '';
  form;

  constructor(private fb: FormBuilder, private auth: AuthService, private router: Router) {
    this.form = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', Validators.required]
    });
  }

  submit(): void {
    if (this.form.invalid) return;
    this.loading = true;
    this.error = '';
    this.auth.login(this.form.getRawValue() as AuthPayload).subscribe({
      next: () =>
        this.auth.loadCurrentUser().subscribe({
          next: () => this.router.navigate(['/dashboard']),
          error: e => {
            this.loading = false;
            this.error = extractApiError(e, 'Signed in, but could not load your account.');
          }
        }),
      error: e => {
        this.loading = false;
        this.error = extractApiError(e, 'Unable to sign in. Check your email and password.');
      }
    });
  }
}
