import { Component, HostListener, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { LearnerService } from '../../../core/services/learner.service';
import { ToastService } from '../../../core/services/toast.service';
import { CandidateCredentials, Learner } from '../../../core/models/models';
import { errorText, initials } from '../../../core/utils';

interface IssuedCredentials {
  data: CandidateCredentials;
  reason: 'created' | 'reset';
}

@Component({
  selector: 'app-learners',
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './learners.html'
})
export class Learners implements OnInit {
  private fb = inject(FormBuilder);
  private api = inject(LearnerService);
  private toast = inject(ToastService);

  initials = initials;

  learners = signal<Learner[]>([]);
  loading = signal(true);
  loadError = signal('');
  search = signal('');

  filtered = computed(() => {
    const q = this.search().trim().toLowerCase();
    return q
      ? this.learners().filter(
          (l) =>
            l.name.toLowerCase().includes(q) ||
            l.email.toLowerCase().includes(q) ||
            l.cohort.toLowerCase().includes(q)
        )
      : this.learners();
  });

  // ── Add candidate dialog ─────────────────────────
  addOpen = signal(false);
  saving = signal(false);
  formError = signal('');
  emailError = signal('');

  form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    cohort: ['', [Validators.required, Validators.maxLength(100)]]
  });

  // ── Reset password confirm and one-time credentials ─
  resetTarget = signal<Learner | null>(null);
  resetting = signal(false);
  credentials = signal<IssuedCredentials | null>(null);
  copied = signal<'user' | 'pass' | null>(null);

  constructor() {
    this.form.controls.email.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.emailError.set(''));
  }

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.loadError.set('');
    this.api.getAll().subscribe({
      next: (list) => {
        this.learners.set(list);
        this.loading.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.loadError.set(errorText(err));
        this.loading.set(false);
      }
    });
  }

  onSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
  }

  // ── Add candidate ────────────────────────────────
  openAdd(): void {
    this.form.reset({ name: '', email: '', cohort: '' });
    this.formError.set('');
    this.emailError.set('');
    this.addOpen.set(true);
  }

  @HostListener('document:keydown.escape')
  closeDialogs(): void {
    if (!this.saving() && !this.resetting()) {
      this.addOpen.set(false);
      this.resetTarget.set(null);
    }
  }

  saveCandidate(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    this.saving.set(true);
    this.formError.set('');

    this.api
      .create({ name: raw.name.trim(), email: raw.email.trim(), cohort: raw.cohort.trim() })
      .subscribe({
        next: (created) => {
          this.learners.update((list) => [
            ...list,
            { id: created.learnerId, name: created.name, cohort: created.cohort, email: created.username }
          ]);
          this.saving.set(false);
          this.addOpen.set(false);
          this.credentials.set({ data: created, reason: 'created' });
        },
        error: (err: HttpErrorResponse) => {
          this.saving.set(false);
          if (err.status === 409) {
            this.emailError.set('A user with this email already exists.');
          } else {
            this.formError.set(errorText(err));
          }
        }
      });
  }

  // ── Reset password ───────────────────────────────
  askReset(learner: Learner): void {
    this.resetTarget.set(learner);
  }

  confirmReset(): void {
    const target = this.resetTarget();
    if (!target) return;

    this.resetting.set(true);
    this.api.resetPassword(target.id).subscribe({
      next: (data) => {
        this.resetting.set(false);
        this.resetTarget.set(null);
        this.credentials.set({ data, reason: 'reset' });
      },
      error: (err: HttpErrorResponse) => {
        this.resetting.set(false);
        this.resetTarget.set(null);
        this.toast.error(errorText(err));
      }
    });
  }

  // ── One-time credentials ─────────────────────────
  async copy(text: string, which: 'user' | 'pass'): Promise<void> {
    try {
      await navigator.clipboard.writeText(text);
      this.copied.set(which);
      setTimeout(() => this.copied.set(null), 1800);
    } catch {
      this.toast.error('Could not copy. Please select and copy it manually.');
    }
  }

  closeCredentials(): void {
    this.credentials.set(null);
    this.copied.set(null);
  }
}