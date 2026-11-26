import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { Role } from '../models/models';
import { homeFor } from '../navigation';

// ── Login page: signed-in users go to their own home ─
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.isLoggedIn() ? router.parseUrl(homeFor(auth.user())) : true;
};

// ── Any signed-in user ───────────────────────────────
export const loggedInGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.isLoggedIn() ? true : router.parseUrl('/login');
};

// ── One specific role (after the first-login password change) ─
export function roleGuard(role: Role): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const user = auth.user();

    if (!user) return router.parseUrl('/login');
    if (user.mustChangePassword) return router.parseUrl('/change-password');
    if (user.role !== role) return router.parseUrl(homeFor(user));
    return true;
  };
}