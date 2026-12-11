import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { Subscription } from 'rxjs';
import { ApiService } from '../services/api.service';
import { Scheme, SchemeRule } from '../models';
import { extractApiError } from '../utils/error.util';

const NUMERIC_FIELDS = new Set(['income', 'age']);
const NUMERIC_OPERATORS = ['<', '<=', '>', '>=', '=', '==', '!=', 'BETWEEN'];
const TEXT_OPERATORS = ['=', '==', '!=', 'IN'];

@Component({
  selector: 'app-admin',
  template: `
<section class="page-heading">
  <div>
    <div class="eyebrow">ADMINISTRATION</div>
    <h1>Scheme management</h1>
    <p class="muted">Add schemes and configure the additional eligibility rules used by the engine.</p>
  </div>
  <span class="role-pill admin-pill">ADMIN ACCESS</span>
</section>
<div class="admin-grid">
  <section class="content-card">
    <div class="card-heading">
      <div>
        <h2>Create a scheme</h2>
        <p class="muted">Set the base eligibility criteria.</p>
      </div>
      <span class="step-tag">01</span>
    </div>
    <form [formGroup]="schemeForm" (ngSubmit)="createScheme()">
      <label>Scheme name <span class="required">*</span><input formControlName="name" placeholder="e.g. Education Support Scheme"></label>
      <label>Description<textarea rows="3" formControlName="description" placeholder="Briefly describe the scheme"></textarea></label>
      <div class="form-grid compact">
        <label>Minimum income (₹)<input type="number" min="0" formControlName="minIncome" placeholder="No minimum"></label>
        <label>Maximum income (₹)<input type="number" min="0" formControlName="maxIncome" placeholder="No maximum"></label>
        <label>Minimum age<input type="number" min="0" formControlName="minAge" placeholder="No minimum"></label>
        <label>Maximum age<input type="number" min="0" formControlName="maxAge" placeholder="No maximum"></label>
        <label>Caste / category<input formControlName="caste" placeholder="ALL, OBC, SC…"></label>
        <label>State<input formControlName="state" placeholder="ALL or state name"></label>
        <label class="full">Occupation<input formControlName="occupation" placeholder="ALL or occupation"></label>
      </div>
      <p class="hint">Leave a criterion empty or enter ALL for no restriction.</p>
      <p class="error" *ngIf="schemeError">{{ schemeError }}</p>
      <p class="success-message" *ngIf="schemeSuccess">{{ schemeSuccess }}</p>
      <button class="btn btn-primary btn-block" [disabled]="schemeForm.invalid || creating">{{ creating ? 'Creating…' : 'Create scheme' }}</button>
    </form>
  </section>

  <section class="content-card">
    <div class="card-heading">
      <div>
        <h2>Add an eligibility rule</h2>
        <p class="muted">Add an additional condition to an existing scheme.</p>
      </div>
      <span class="step-tag">02</span>
    </div>
    <form [formGroup]="ruleForm" (ngSubmit)="addRule()">
      <label>Select scheme <span class="required">*</span>
        <select formControlName="schemeId">
          <option value="">Choose a scheme</option>
          <option *ngFor="let s of schemes" [value]="s.id">{{ s.name }} (#{{ s.id }})</option>
        </select>
      </label>
      <label>Profile field <span class="required">*</span>
        <select formControlName="fieldName">
          <option value="income">Income</option>
          <option value="age">Age</option>
          <option value="caste">Caste</option>
          <option value="state">State</option>
          <option value="occupation">Occupation</option>
        </select>
      </label>
      <label>Operator <span class="required">*</span>
        <select formControlName="operator">
          <option *ngFor="let op of availableOperators" [value]="op">{{ op }}</option>
        </select>
      </label>
      <label>Expected value <span class="required">*</span>
        <input formControlName="value" [placeholder]="valuePlaceholder">
      </label>
      <p class="hint">{{ valueHint }}</p>
      <p class="error" *ngIf="ruleError">{{ ruleError }}</p>
      <p class="success-message" *ngIf="ruleSuccess">{{ ruleSuccess }}</p>
      <button class="btn btn-primary btn-block" [disabled]="ruleForm.invalid || addingRule">{{ addingRule ? 'Adding rule…' : 'Add rule' }}</button>
    </form>

    <div class="rules-panel" *ngIf="selectedSchemeId">
      <div class="rules-header">
        <strong>Configured rules</strong>
        <span class="muted" *ngIf="loadingRules">Loading…</span>
      </div>
      <ul class="rule-list" *ngIf="!loadingRules && selectedRules.length">
        <li *ngFor="let r of selectedRules">
          <span><code>{{ r.fieldName }}</code> {{ r.operator }} <strong>{{ r.value }}</strong></span>
          <button type="button" class="btn-icon-danger" (click)="deleteRule(r)" title="Remove rule">✕</button>
        </li>
      </ul>
      <p class="muted" *ngIf="!loadingRules && !selectedRules.length">No additional rules configured for this scheme.</p>
    </div>
  </section>
</div>

<section class="content-card admin-list">
  <div class="card-heading">
    <div>
      <h2>Existing schemes</h2>
      <p class="muted">Schemes currently stored in the backend.</p>
    </div>
    <button class="btn btn-outline btn-sm" (click)="loadSchemes()">Refresh</button>
  </div>
  <div class="table-wrap">
    <table>
      <thead>
        <tr>
          <th>ID</th>
          <th>Scheme</th>
          <th>Income range</th>
          <th>Age range</th>
          <th>Caste</th>
          <th>State</th>
          <th>Occupation</th>
          <th>Actions</th>
        </tr>
      </thead>
      <tbody>
        <tr *ngFor="let s of schemes">
          <td>#{{ s.id }}</td>
          <td><strong>{{ s.name }}</strong></td>
          <td>{{ money(s.minIncome) }} – {{ money(s.maxIncome) }}</td>
          <td>{{ s.minAge ?? '—' }} – {{ s.maxAge ?? '—' }}</td>
          <td>{{ s.caste || 'ALL' }}</td>
          <td>{{ s.state || 'ALL' }}</td>
          <td>{{ s.occupation || 'ALL' }}</td>
          <td>
            <button type="button" class="btn btn-outline btn-sm btn-danger-outline" (click)="deleteScheme(s)" [disabled]="deletingSchemeId === s.id">
              {{ deletingSchemeId === s.id ? 'Deleting…' : 'Delete' }}
            </button>
          </td>
        </tr>
      </tbody>
    </table>
    <p class="muted" *ngIf="!schemes.length">No schemes found.</p>
  </div>
</section>`
})
export class AdminComponent implements OnInit, OnDestroy {
  schemes: Scheme[] = [];
  selectedRules: SchemeRule[] = [];
  creating = false;
  addingRule = false;
  loadingRules = false;
  deletingSchemeId: number | null = null;
  schemeError = '';
  schemeSuccess = '';
  ruleError = '';
  ruleSuccess = '';
  private readonly subs = new Subscription();

  schemeForm;
  ruleForm;

  constructor(private fb: FormBuilder, private api: ApiService) {
    this.schemeForm = this.fb.group({
      name: ['', [Validators.required, Validators.maxLength(200)]],
      description: ['', [Validators.maxLength(2000)]],
      minIncome: [null as number | null, [Validators.min(0)]],
      maxIncome: [null as number | null, [Validators.min(0)]],
      minAge: [null as number | null, [Validators.min(0)]],
      maxAge: [null as number | null, [Validators.min(0)]],
      caste: ['ALL', [Validators.maxLength(50)]],
      state: ['ALL', [Validators.maxLength(100)]],
      occupation: ['ALL', [Validators.maxLength(100)]]
    });

    this.ruleForm = this.fb.group({
      schemeId: ['', Validators.required],
      fieldName: ['income', Validators.required],
      operator: ['>=', Validators.required],
      value: ['', [Validators.required, Validators.maxLength(500)]]
    });
  }

  get availableOperators(): string[] {
    const field = this.ruleForm.get('fieldName')?.value || 'income';
    return NUMERIC_FIELDS.has(field) ? NUMERIC_OPERATORS : TEXT_OPERATORS;
  }

  get selectedSchemeId(): number | null {
    const raw = this.ruleForm.get('schemeId')?.value;
    const id = raw ? Number(raw) : NaN;
    return Number.isFinite(id) && id > 0 ? id : null;
  }

  get valuePlaceholder(): string {
    const field = this.ruleForm.get('fieldName')?.value || 'income';
    const op = this.ruleForm.get('operator')?.value || '>=';
    if (op === 'BETWEEN') return field === 'age' ? 'e.g. 18,30' : 'e.g. 100000,300000';
    if (op === 'IN') return field === 'caste' ? 'e.g. SC,OBC,ST' : 'e.g. Student,Farmer';
    if (field === 'income') return 'e.g. 250000';
    if (field === 'age') return 'e.g. 18';
    return field === 'state' ? 'e.g. Madhya Pradesh' : 'e.g. Student';
  }

  get valueHint(): string {
    const op = this.ruleForm.get('operator')?.value;
    if (op === 'BETWEEN') return 'Enter min,max (example: 100000,300000).';
    if (op === 'IN') return 'Enter comma-separated values (example: SC,OBC,ST).';
    return NUMERIC_FIELDS.has(this.ruleForm.get('fieldName')?.value || '')
      ? 'Enter a numeric value for comparison.'
      : 'Enter the expected text value (case-insensitive).';
  }

  ngOnInit(): void {
    this.loadSchemes();

    this.subs.add(
      this.ruleForm.get('fieldName')!.valueChanges.subscribe(field => {
        const validOps = NUMERIC_FIELDS.has(field || '') ? NUMERIC_OPERATORS : TEXT_OPERATORS;
        const currentOp = this.ruleForm.get('operator')?.value || '';
        if (!validOps.includes(currentOp)) {
          this.ruleForm.patchValue({ operator: NUMERIC_FIELDS.has(field || '') ? '>=' : '=' });
        }
      })
    );

    this.subs.add(
      this.ruleForm.get('schemeId')!.valueChanges.subscribe(rawId => {
        const id = rawId ? Number(rawId) : NaN;
        if (Number.isFinite(id) && id > 0) {
          this.loadRules(id);
        } else {
          this.selectedRules = [];
        }
      })
    );
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
  }

  loadSchemes(): void {
    this.api.getSchemes().subscribe({
      next: s => (this.schemes = s),
      error: e => (this.schemeError = extractApiError(e, 'Unable to load schemes. Check your admin session.'))
    });
  }

  loadRules(schemeId: number): void {
    this.loadingRules = true;
    this.api.getSchemeRules(schemeId).subscribe({
      next: rules => {
        this.selectedRules = rules;
        this.loadingRules = false;
      },
      error: () => {
        this.selectedRules = [];
        this.loadingRules = false;
      }
    });
  }

  createScheme(): void {
    if (this.schemeForm.invalid) return;
    const v = this.schemeForm.getRawValue();
    if (v.minIncome != null && v.maxIncome != null && Number(v.minIncome) > Number(v.maxIncome)) {
      this.schemeError = 'Minimum income cannot exceed maximum income.';
      return;
    }
    if (v.minAge != null && v.maxAge != null && Number(v.minAge) > Number(v.maxAge)) {
      this.schemeError = 'Minimum age cannot exceed maximum age.';
      return;
    }

    const payload: any = { ...v, name: (v.name || '').trim(), description: (v.description || '').trim() || null };
    for (const k of ['minIncome', 'maxIncome', 'minAge', 'maxAge']) {
      if (payload[k] === '' || payload[k] === null) payload[k] = null;
    }
    for (const k of ['caste', 'state', 'occupation']) {
      payload[k] = (payload[k] || 'ALL').trim() || 'ALL';
    }

    this.creating = true;
    this.schemeError = '';
    this.schemeSuccess = '';
    this.api.createScheme(payload).subscribe({
      next: s => {
        this.creating = false;
        this.schemeSuccess = `“${s.name}” was created successfully (ID #${s.id}).`;
        this.schemeForm.reset({
          name: '',
          description: '',
          minIncome: null,
          maxIncome: null,
          minAge: null,
          maxAge: null,
          caste: 'ALL',
          state: 'ALL',
          occupation: 'ALL'
        });
        this.loadSchemes();
      },
      error: e => {
        this.creating = false;
        this.schemeError = extractApiError(e, 'Could not create scheme. Confirm you are signed in as ADMIN.');
      }
    });
  }

  addRule(): void {
    if (this.ruleForm.invalid) return;
    const v = this.ruleForm.getRawValue();
    const schemeId = Number(v.schemeId);
    this.addingRule = true;
    this.ruleError = '';
    this.ruleSuccess = '';
    this.api
      .addRule(schemeId, {
        fieldName: v.fieldName || '',
        operator: v.operator || '',
        value: (v.value || '').trim()
      })
      .subscribe({
        next: r => {
          this.addingRule = false;
          this.ruleSuccess = `Rule added: ${r.fieldName} ${r.operator} ${r.value}`;
          this.ruleForm.patchValue({ value: '' });
          this.loadRules(schemeId);
        },
        error: e => {
          this.addingRule = false;
          this.ruleError = extractApiError(e, 'Could not add rule. Check the selected scheme and your admin access.');
        }
      });
  }

  deleteRule(rule: SchemeRule): void {
    this.ruleError = '';
    this.ruleSuccess = '';
    this.api.deleteRule(rule.schemeId, rule.id).subscribe({
      next: () => {
        this.selectedRules = this.selectedRules.filter(r => r.id !== rule.id);
        this.ruleSuccess = `Removed rule: ${rule.fieldName} ${rule.operator} ${rule.value}`;
      },
      error: e => {
        this.ruleError = extractApiError(e, 'Could not remove rule.');
      }
    });
  }

  deleteScheme(scheme: Scheme): void {
    this.schemeError = '';
    this.schemeSuccess = '';
    this.deletingSchemeId = scheme.id;
    this.api.deleteScheme(scheme.id).subscribe({
      next: () => {
        this.deletingSchemeId = null;
        this.schemes = this.schemes.filter(s => s.id !== scheme.id);
        if (this.selectedSchemeId === scheme.id) {
          this.ruleForm.patchValue({ schemeId: '' });
          this.selectedRules = [];
        }
        this.schemeSuccess = `Deleted scheme “${scheme.name}” (#${scheme.id}).`;
      },
      error: e => {
        this.deletingSchemeId = null;
        this.schemeError = extractApiError(e, 'Could not delete scheme.');
      }
    });
  }

  money(v: number | null | undefined): string {
    return v == null ? 'No limit' : '₹' + Number(v).toLocaleString('en-IN');
  }
}
