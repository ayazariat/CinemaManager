import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { SessionView } from '../../core/models/session';
import { AvailableSeat, PaymentResult, ReservationHistory, ReservationPayload, ReservationQuote, ReservationView } from '../../core/models/reservation';
import { ReservationService } from '../../core/services/reservation.service';
import { SessionService } from '../../core/services/session.service';
import { AuthService } from '../../core/services/auth.service';

@Component({
  standalone: true,
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule],
  templateUrl: './reservations.html',
  styleUrl: './reservations.scss',
})
export class ReservationsPage {
  private readonly api = inject(ReservationService);
  private readonly sessionsApi = inject(SessionService);
  private readonly fb = inject(FormBuilder);
  readonly auth = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly sessions = signal<SessionView[]>([]);
  readonly seats = signal<AvailableSeat[]>([]);
  readonly selectedSeatIds = signal<number[]>([]);
  readonly quote = signal<ReservationQuote | null>(null);
  readonly current = signal<ReservationView | null>(null);
  readonly history = signal<ReservationHistory[]>([]);
  readonly sessionReservations = signal<ReservationView[]>([]);
  readonly loading = signal(true);
  readonly loadingSeats = signal(false);
  readonly quoting = signal(false);
  readonly creating = signal(false);
  readonly paying = signal(false);
  readonly cancelling = signal(false);
  readonly refunding = signal(false);
  readonly error = signal('');
  readonly notice = signal('');

  readonly form = this.fb.nonNullable.group({
    sessionId: ['', Validators.required],
    nom: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(180)]],
    age: [30, [Validators.required, Validators.min(0), Validators.max(120)]],
    justificatifEtudiantValide: [false],
  });

  constructor() {
    const user = this.auth.user();
    if (user?.role === 'CLIENT') this.form.patchValue({ nom: user.name, email: user.email });
    this.sessionsApi.getSessions().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (sessions) => { this.sessions.set([...sessions].sort((a, b) => a.dateTime.localeCompare(b.dateTime))); this.loading.set(false); },
      error: (error: unknown) => { this.error.set(this.apiError(error)); this.loading.set(false); },
    });
    this.form.controls.sessionId.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((value) => this.changeSession(value));
    this.form.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.quote.set(null));
  }

  changeSession(value: string): void {
    this.error.set(''); this.notice.set(''); this.seats.set([]); this.selectedSeatIds.set([]);
    this.quote.set(null); this.current.set(null); this.history.set([]);
    const id = Number(value);
    if (!Number.isSafeInteger(id) || id < 1) return;
    this.loadSessionData(id);
  }

  private loadSessionData(id: number): void {
    this.loadingSeats.set(true);
    this.api.getAvailableSeats(id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (seats) => { this.seats.set(seats); this.loadingSeats.set(false); },
      error: (error: unknown) => { this.error.set(this.apiError(error)); this.loadingSeats.set(false); },
    });
    if (this.auth.user()?.role === 'ADMIN') {
      this.api.getSessionReservations(id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: (items) => this.sessionReservations.set(items),
        error: (error: unknown) => this.error.set(this.apiError(error)),
      });
    } else this.sessionReservations.set([]);
  }

  toggleSeat(seat: AvailableSeat): void {
    if (!seat.disponible || this.current()) return;
    this.selectedSeatIds.update((ids) => ids.includes(seat.id) ? ids.filter((id) => id !== seat.id) : [...ids, seat.id]);
    this.quote.set(null);
  }

  isSelected(id: number): boolean { return this.selectedSeatIds().includes(id); }

  estimate(): void {
    this.form.markAllAsTouched();
    const value = this.form.getRawValue();
    if (this.form.invalid || this.selectedSeatIds().length === 0) {
      this.error.set('Complétez le profil client, choisissez une séance et sélectionnez au moins un siège.');
      return;
    }
    this.quoting.set(true); this.error.set(''); this.notice.set('');
    this.api.quote({ sessionId: Number(value.sessionId), age: Number(value.age),
      justificatifEtudiantValide: value.justificatifEtudiantValide, seatIds: this.selectedSeatIds() })
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: (quote) => { this.quote.set(quote); this.quoting.set(false); },
        error: (error: unknown) => { this.error.set(this.apiError(error)); this.quoting.set(false); },
      });
  }

  createReservation(): void {
    this.form.markAllAsTouched();
    const value = this.form.getRawValue();
    const quote = this.quote();
    if (this.form.invalid || !quote || this.selectedSeatIds().length === 0 || this.creating()) return;
    const request: ReservationPayload = { sessionId: Number(value.sessionId), nom: value.nom.trim(), email: value.email.trim(),
      age: Number(value.age), justificatifEtudiantValide: value.justificatifEtudiantValide,
      seatIds: this.selectedSeatIds(), acteur: 'ESPACE_ADMIN' };
    this.creating.set(true); this.error.set('');
    this.api.create(request).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (reservation) => {
        this.creating.set(false); this.current.set(reservation); this.quote.set(null); this.selectedSeatIds.set([]);
        this.notice.set('Sièges bloqués pendant cinq minutes. Effectuez le paiement avant expiration.');
        this.refreshReservationData(reservation.id); this.loadSessionData(reservation.sessionId);
      },
      error: (error: unknown) => { this.error.set(this.apiError(error)); this.creating.set(false); },
    });
  }

  pay(): void {
    const reservation = this.current();
    if (!reservation || reservation.statut !== 'EN_ATTENTE' || this.paying()) return;
    this.paying.set(true); this.error.set('');
    this.api.pay(reservation.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (payment: PaymentResult) => {
        this.current.update((item) => item ? { ...item, statut: payment.statutReservation, statutPaiement: payment.statut } : item);
        this.paying.set(false); this.notice.set(`Paiement simulé accepté · référence ${payment.reference ?? ''}`);
        this.refreshReservationData(reservation.id); this.loadSessionData(reservation.sessionId);
      },
      error: (error: unknown) => { this.error.set(this.apiError(error)); this.paying.set(false); this.refreshReservationData(reservation.id); this.loadSessionData(reservation.sessionId); },
    });
  }

  cancel(): void {
    const reservation = this.current();
    if (!reservation || !['EN_ATTENTE', 'CONFIRMEE'].includes(reservation.statut) || this.cancelling()) return;
    this.cancelling.set(true); this.error.set('');
    this.api.cancel(reservation.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (updated) => {
        this.current.set(updated); this.cancelling.set(false);
        this.notice.set(updated.statut === 'REMBOURSEE' ? 'Réservation annulée et paiement remboursé.' : 'Réservation annulée; les sièges sont libérés.');
        this.refreshReservationData(updated.id); this.loadSessionData(updated.sessionId);
      },
      error: (error: unknown) => { this.error.set(this.apiError(error)); this.cancelling.set(false); this.refreshReservationData(reservation.id); this.loadSessionData(reservation.sessionId); },
    });
  }

  refund(): void {
    const reservation = this.current();
    if (!reservation || reservation.statut !== 'ANNULEE' || reservation.statutPaiement !== 'PAYE' || this.refunding()) return;
    this.refunding.set(true); this.error.set('');
    this.api.refund(reservation.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (updated) => {
        this.current.set(updated); this.refunding.set(false);
        this.notice.set('Remboursement effectue et enregistre.');
        this.refreshReservationData(updated.id); this.loadSessionData(updated.sessionId);
      },
      error: (error: unknown) => { this.error.set(this.apiError(error)); this.refunding.set(false); this.refreshReservationData(reservation.id); },
    });
  }

  statusLabel(status: string): string {
    return ({ EN_ATTENTE: 'En attente', CONFIRMEE: 'Confirmée', ANNULEE: 'Annulée', REMBOURSEE: 'Remboursée', EXPIREE: 'Expirée' } as Record<string, string>)[status] ?? status;
  }

  seatLabels(reservation: ReservationView): string {
    return reservation.sieges.map((seat) => `${seat.rangee}${seat.numero}`).join(', ');
  }

  private refreshReservationData(id: number): void {
    this.api.history(id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (history) => this.history.set(history),
      error: (error: unknown) => this.error.set(this.apiError(error)),
    });
  }

  private apiError(error: unknown): string {
    const body = (error as { error?: { message?: string; error?: string } })?.error;
    return body?.message || body?.error || 'Le backend est indisponible. Vérifiez sa connexion.';
  }
}
