import { LoginResponse } from './models/models';

// ── Where should this user land? ─────────────────────
export function homeFor(user: LoginResponse | null): string {
  if (!user) return '/login';
  if (user.mustChangePassword) return '/change-password';
  return user.role === 'COORDINATOR' ? '/coordinator/dashboard' : '/my-training';
}