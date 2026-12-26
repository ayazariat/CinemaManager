import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { environment } from '../../../environments/environment';
import { ReservationView } from '../../core/models/reservation';

@Component({ standalone: true, imports: [DatePipe, DecimalPipe, FormsModule], templateUrl: './admin-reservations.html', styleUrl: './admin-reservations.scss' })
export class AdminReservationsPage {
  private readonly http = inject(HttpClient);
  readonly rows = signal<ReservationView[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');
  search = ''; status = ''; from = ''; to = '';
  constructor() { this.load(); }
  load(): void {
    this.loading.set(true); this.error.set('');
    let params = new HttpParams();
    if (this.search.trim()) params = params.set('recherche', this.search.trim());
    if (this.status) params = params.set('statut', this.status);
    if (this.from) params = params.set('debut', this.from);
    if (this.to) params = params.set('fin', this.to);
    this.http.get<ReservationView[]>(`${environment.apiUrl}/admin/reservations`, { params }).subscribe({
      next: value => { this.rows.set(value); this.loading.set(false); },
      error: () => { this.error.set('Impossible de charger les réservations.'); this.loading.set(false); },
    });
  }
  seats(row: ReservationView): string { return row.sieges.map(s => `${s.rangee}${s.numero}`).join(', ') || '—'; }
}
