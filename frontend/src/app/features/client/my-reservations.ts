import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { PaymentResult, ReservationView } from '../../core/models/reservation';
import { ReservationService } from '../../core/services/reservation.service';

@Component({
  standalone: true,
  imports: [DatePipe, DecimalPipe, RouterLink],
  templateUrl: './my-reservations.html',
  styleUrl: './client.scss',
})
export class MyReservationsPage {
  private readonly api = inject(ReservationService);
  private readonly destroyRef = inject(DestroyRef);
  readonly rows = signal<ReservationView[]>([]);
  readonly payments = new Map<number, PaymentResult | null>();
  readonly loading = signal(true);
  readonly error = signal('');
  readonly notice = signal('');
  readonly busyId = signal<number | null>(null);
  readonly filter = signal('');
  readonly search = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api
      .mine()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (rows) => {
          this.rows.set(rows);
          this.loading.set(false);
          rows.forEach((row) => this.loadPayment(row.id));
        },
        error: (error: unknown) => {
          this.error.set(this.apiError(error));
          this.loading.set(false);
        },
      });
  }

  loadPayment(id: number): void {
    this.api
      .getPayment(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (payment) => this.payments.set(id, payment),
        error: () => this.payments.set(id, null),
      });
  }

  cancel(reservation: ReservationView): void {
    if (!['EN_ATTENTE', 'CONFIRMEE'].includes(reservation.statut) || this.busyId()) return;
    this.busyId.set(reservation.id);
    this.error.set('');
    this.notice.set('');
    this.api
      .cancel(reservation.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => {
          this.rows.update((rows) => rows.map((row) => (row.id === updated.id ? updated : row)));
          this.busyId.set(null);
          this.notice.set(
            updated.statut === 'REMBOURSEE'
              ? 'Réservation annulée et paiement remboursé.'
              : 'Réservation annulée; les sièges sont libérés.',
          );
          this.loadPayment(updated.id);
        },
        error: (error: unknown) => {
          this.error.set(this.apiError(error));
          this.busyId.set(null);
        },
      });
  }

  refund(reservation: ReservationView): void {
    if (reservation.statut !== 'ANNULEE' || reservation.statutPaiement !== 'PAYE' || this.busyId())
      return;
    this.busyId.set(reservation.id);
    this.error.set('');
    this.notice.set('');
    this.api
      .refund(reservation.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => {
          this.rows.update((rows) => rows.map((row) => (row.id === updated.id ? updated : row)));
          this.busyId.set(null);
          this.notice.set('Remboursement effectué.');
          this.loadPayment(updated.id);
        },
        error: (error: unknown) => {
          this.error.set(this.apiError(error));
          this.busyId.set(null);
        },
      });
  }

  visible(): ReservationView[] {
    const query = this.search().trim().toLocaleLowerCase();
    return this.rows().filter(
      (row) =>
        (!query || `${row.film} ${row.client} ${row.id}`.toLocaleLowerCase().includes(query)) &&
        (!this.filter() || row.statut === this.filter()),
    );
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

  seatLabels(row: ReservationView): string {
    return row.sieges.map((seat) => `${seat.rangee}${seat.numero}`).join(', ') || '—';
  }
  paymentLabel(id: number): string {
    return this.payments.get(id)?.statut ?? '—';
  }
  paymentReference(id: number): string {
    return this.payments.get(id)?.reference ?? '';
  }
  canCancel(row: ReservationView): boolean {
    return ['EN_ATTENTE', 'CONFIRMEE'].includes(row.statut);
  }
  canRefund(row: ReservationView): boolean {
    return row.statut === 'ANNULEE' && row.statutPaiement === 'PAYE';
  }

  private apiError(error: unknown): string {
    const body = (error as { error?: { message?: string } })?.error;
    return body?.message || 'Le backend est indisponible. Vérifiez sa connexion.';
  }
}
