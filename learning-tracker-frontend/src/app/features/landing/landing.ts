import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { homeFor } from '../../core/navigation';
import { Logo } from '../../shared/logo/logo';

@Component({
  selector: 'app-landing',
  imports: [RouterLink, Logo],
  templateUrl: './landing.html',
  styleUrl: './landing.css'
})
export class Landing {
  auth = inject(AuthService);
  home = computed(() => homeFor(this.auth.user()));
  year = new Date().getFullYear();

  scrollTo(id: string): void {
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
}