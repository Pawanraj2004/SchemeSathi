import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { ApiService } from '../services/api.service';
import { extractApiError } from '../utils/error.util';

@Component({
  selector: 'app-profile',
  template: `
<section class="page-heading">
  <div>
    <div class="eyebrow">YOUR INFORMATION</div>
    <h1>My profile</h1>
    <p class="muted">These details are used by the eligibility engine to evaluate schemes.</p>
  </div>
</section>
<div class="content-card form-card">
  <div class="card-heading">
    <div>
      <h2>Personal and economic details</h2>
      <p class="muted">Keep your information accurate and current.</p>
    </div>
    <span class="step-tag">PROFILE</span>
  </div>
  <form [formGroup]="form" (ngSubmit)="save()">
    <div class="form-grid">
      <label>Age <span class="required">*</span><input type="number" min="1" max="120" formControlName="age" placeholder="e.g. 25"><small>Enter an age between 1 and 120.</small></label>
      <label>Annual income (₹) <span class="required">*</span><input type="number" min="0" step="0.01" formControlName="income" placeholder="e.g. 250000"></label>
      <label>Caste / category <span class="required">*</span><input formControlName="caste" placeholder="e.g. OBC, SC, ST, General"></label>
      <label>Occupation <span class="required">*</span><input formControlName="occupation" placeholder="e.g. Student, Farmer, Salaried"></label>
      <label class="full">State / UT <span class="required">*</span><input formControlName="state" placeholder="e.g. Madhya Pradesh"></label>
    </div>
    <p class="error" *ngIf="error">{{ error }}</p>
    <p class="success-message" *ngIf="success">{{ success }}</p>
    <div class="form-actions">
      <span class="muted">Fields marked * are required.</span>
      <button class="btn btn-primary" [disabled]="form.invalid || saving">{{ saving ? 'Saving…' : 'Save profile' }}</button>
    </div>
  </form>
</div>`
})
export class ProfileComponent implements OnInit {
  saving = false;
  error = '';
  success = '';
  form;

  constructor(private fb: FormBuilder, private api: ApiService) {
    this.form = this.fb.group({
      age: [null as number | null, [Validators.required, Validators.min(1), Validators.max(120)]],
      income: [null as number | null, [Validators.required, Validators.min(0)]],
      caste: ['', [Validators.required, Validators.maxLength(50)]],
      occupation: ['', [Validators.required, Validators.maxLength(100)]],
      state: ['', [Validators.required, Validators.maxLength(100)]]
    });
  }

  ngOnInit(): void {
    this.api.getProfile().subscribe({
      next: p => this.form.patchValue(p),
      error: e => {
        if (e.status !== 404) {
          this.error = extractApiError(e, 'Unable to load your saved profile.');
        }
      }
    });
  }

  save(): void {
    if (this.form.invalid) return;
    this.saving = true;
    this.error = '';
    this.success = '';
    this.api.saveProfile(this.form.getRawValue() as any).subscribe({
      next: () => {
        this.saving = false;
        this.success = 'Your profile has been saved successfully.';
      },
      error: e => {
        this.saving = false;
        this.error = extractApiError(e, 'Could not save your profile. Please try again.');
      }
    });
  }
}
