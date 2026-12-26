import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AdminService, DashboardStats } from '../../core/services/admin.service';
import { ReservationView } from '../../core/models/reservation';

@Component({
  standalone: true,
  imports: [DatePipe, DecimalPipe, RouterLink],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class DashboardPage {
  private readonly api = inject(AdminService);
  readonly stats = signal<DashboardStats | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly recent = computed<ReservationView[]>(() => this.stats()?.dernieres ?? []);
  readonly activityBars = computed(() => {
    const s = this.stats();
    const values = s ? [s.films, s.salles, s.seances] : [0, 0, 0];
    const max = Math.max(...values, 1);
    return values.map((value) => Math.max(8, Math.round((value / max) * 100)));
  });
  readonly statusMix = computed(() => {
    const s = this.stats();
    if (!s) return [];
    const rows = [
      { label: 'Confirmées', value: s.confirmees, tone: 'tone-0' },
      { label: 'En attente', value: s.enAttente, tone: 'tone-1' },
      { label: 'Annulées', value: s.annulees, tone: 'tone-2' },
      { label: 'Remboursées', value: s.remboursees, tone: 'tone-3' },
    ];
    const max = Math.max(...rows.map((row) => row.value), 1);
    return rows.map((row) => ({
      ...row,
      percent: Math.max(6, Math.round((row.value / max) * 100)),
    }));
  });

  constructor() {
    this.refresh();
  }

  refresh(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.dashboard().subscribe({
      next: (stats) => {
        this.stats.set(stats);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(this.errorMessage(error));
        this.loading.set(false);
      },
    });
  }

  statusLabel(status: string): string {
    return (
      (
        {
          EN_ATTENTE: 'En attente',
          CONFIRMEE: 'Confirmée',
          ANNULEE: 'Annulée',
          REMBOURSEE: 'Remboursée',
          EXPIREE: 'Expirée',
        } as Record<string, string>
      )[status] ?? status
    );
  }

  private errorMessage(error: unknown): string {
    const message = (error as { error?: { message?: string } })?.error?.message;
    return message || 'Connexion à l’API indisponible. Vérifiez que le backend est démarré.';
  }
}
