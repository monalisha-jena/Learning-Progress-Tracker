import { HttpErrorResponse } from '@angular/common/http';

export function errorText(
  err: HttpErrorResponse,
  fallback = 'Something went wrong. Please try again.'
): string {
  if (err.status === 0) {
    return 'Cannot reach the server. Please check your connection and try again.';
  }
  const message = err.error?.message;
  return typeof message === 'string' && message ? message : fallback;
}

export function initials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return '?';
  const first = parts[0][0];
  const last = parts.length > 1 ? parts[parts.length - 1][0] : '';
  return (first + last).toUpperCase();
}