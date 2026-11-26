import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { homeFor } from '../../../core/navigation';
import { Logo } from '../../../shared/logo/logo';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, Logo],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class Login {
  private fb = inject(FormBuilder);
  private auth = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]]
  });

  loading = signal(false);
  showPassword = signal(false);
  errorMessage = signal('');
  infoMessage = signal(
    this.route.snapshot.queryParamMap.get('reason') === 'expired'
      ? 'Your session has ended. Please sign in again.'
      : ''
  );

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set('');
    this.infoMessage.set('');

    this.auth.login(this.form.getRawValue()).subscribe({
      next: (user) => this.router.navigateByUrl(homeFor(user)),
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.errorMessage.set(this.messageFor(err));
        // ── never keep a submitted password on screen ─
        this.form.controls.password.reset('');
      }
    });
  }

  private messageFor(err: HttpErrorResponse): string {
    if (err.status === 0) {
      return 'Cannot reach the server. Please check your connection and try again.';
    }
    if (err.status === 401 || err.status === 429) {
      return err.error?.message ?? 'Invalid email or password';
    }
    return 'Something went wrong. Please try again.';
  }
}