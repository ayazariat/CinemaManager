import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, UpperCasePipe } from '@angular/common';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/services/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, UpperCasePipe, DatePipe],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  readonly auth = inject(AuthService);
  readonly today = new Date();
  private readonly currentUrl = signal('/dashboard');
  readonly isLoginPage = computed(() => this.currentUrl().split('?')[0] === '/login');
  readonly pageTitle = computed(() => {
    const path = this.currentUrl().split('?')[0];
    if (path.startsWith('/films/') && path !== '/films/catalogue') return 'Fiche film';
    if (path.startsWith('/reserver/')) return 'Réservation';
    return ({
      '/dashboard': 'Dashboard',
      '/movies': 'Films',
      '/rooms': 'Salles',
      '/sessions': 'Séances',
      '/admin/reservations': 'Gestion des réservations',
      '/admin/utilisateurs': 'Utilisateurs',
      '/films': 'Accueil',
      '/films/catalogue': 'Catalogue',
      '/mes-reservations': 'Mes réservations',
      '/login': 'Connexion',
    } as Record<string, string>)[path] ?? 'CinemaManager';
  });

  constructor(router: Router) {
    this.currentUrl.set(router.url || '/dashboard');
    router.events.subscribe(() => this.currentUrl.set(router.url));
  }

  logout(): void { this.auth.logout(); }
}
