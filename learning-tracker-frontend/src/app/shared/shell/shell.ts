import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { homeFor } from '../../core/navigation';
import { Logo } from '../logo/logo';

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Logo],
  templateUrl: './shell.html',
  styleUrl: './shell.css'
})
export class Shell {
  auth = inject(AuthService);
  private router = inject(Router);

  menuOpen = signal(false);
  navOpen = signal(false);

  isCoordinator = computed(() => this.auth.role() === 'COORDINATOR');
  roleLabel = computed(() => (this.isCoordinator() ? 'Coordinator' : 'Candidate'));
  initial = computed(() => (this.auth.user()?.email?.[0] ?? '?').toUpperCase());
  home = computed(() => homeFor(this.auth.user()));

  toggleMenu(): void { this.menuOpen.update((open) => !open); }
  closeMenu(): void { this.menuOpen.set(false); }
  toggleNav(): void { this.navOpen.update((open) => !open); }
  closeNav(): void { this.navOpen.set(false); }

  logout(): void {
    this.closeMenu();
    this.auth.logout().subscribe({
      next: () => this.router.navigateByUrl('/login'),
      error: () => {
        this.auth.clearUser();
        this.router.navigateByUrl('/login');
      }
    });
  }
}