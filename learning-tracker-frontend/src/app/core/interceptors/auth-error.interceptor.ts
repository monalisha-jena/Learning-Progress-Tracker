import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

export const authErrorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      // ── Session ended: back to login ─────────────────
      if (error.status === 401 && !req.url.includes('/auth/login')) {
        auth.clearUser();
        router.navigate(['/login'], { queryParams: { reason: 'expired' } });
      }

      // ── Temporary password still active ──────────────
      if (error.status === 403 && error.error?.code === 'PASSWORD_CHANGE_REQUIRED') {
        router.navigateByUrl('/change-password');
      }

      return throwError(() => error);
    })
  );
};