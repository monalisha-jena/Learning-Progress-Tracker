import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { homeFor } from '../../../core/navigation';
import { Logo } from '../../../shared/logo/logo';

function passwordsMatch(group: AbstractControl): ValidationErrors | null {
  const newPassword = group.get('newPassword')?.value;
  const confirm = group.get('confirmPassword')?.value;
  return newPassword && confirm && newPassword !== confirm ? { mismatch: true } : null;
}

@Component({
  selector: 'app-change-password',
  imports: [ReactiveFormsModule, Logo],
  templateUrl: './change-password.html',
  styleUrl: './change-password.css'
})
export class ChangePassword {
  private fb = inject(FormBuilder);
  private router = inject(Router);
  auth = inject(AuthService);

  form = this.fb.nonNullable.group(
    {
      currentPassword: ['', [Validators.required]],
      newPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72),
        Validators.pattern(/^(?=.*[A-Za-z])(?=.*\d).+$/)]],
      confirmPassword: ['', [Validators.required]]
    },
    { validators: passwordsMatch }
  );

  loading = signal(false);
  showPasswords = signal(false);
  errorMessage = signal('');

  // ── Live checklist ───────────────────────────────
  private newValue = toSignal(this.form.controls.newPassword.valueChanges, { initialValue: '' });
  private confirmValue = toSignal(this.form.controls.confirmPassword.valueChanges, { initialValue: '' });

  hasLength = computed(() => this.newValue().length >= 8);
  hasLetter = computed(() => /[A-Za-z]/.test(this.newValue()));
  hasNumber = computed(() => /\d/.test(this.newValue()));
  matches = computed(() => this.newValue().length > 0 && this.newValue() === this.confirmValue());

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set('');

    const { currentPassword, newPassword } = this.form.getRawValue();

    this.auth.changePassword({ currentPassword, newPassword }).subscribe({
      next: () => this.router.navigateByUrl(homeFor(this.auth.user())),
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.errorMessage.set(
          err.status === 400 && err.error?.message
            ? err.error.message
            : 'Could not change the password. Please try again.'
        );
        this.form.reset();
      }
    });
  }

    cancel(): void {
    this.router.navigateByUrl(homeFor(this.auth.user()));
  }

  signOut(): void {
    this.auth.logout().subscribe({
      next: () => this.router.navigateByUrl('/login'),
      error: () => {
        this.auth.clearUser();
        this.router.navigateByUrl('/login');
      }
    });
  }
}