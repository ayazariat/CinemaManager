import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { switchMap } from 'rxjs';
import { onPosterError, posterSrc } from '../../core/media';

// Styles partagés du flux de réservation (plan de salle, étapes, récapitulatif).
import {
  AvailableSeat,
  PaymentResult,
  ReservationHistory,
  ReservationPayload,
  ReservationQuote,
  ReservationView,
} from '../../core/models/reservation';
import { ReservationService } from '../../core/services/reservation.service';
import { SessionService } from '../../core/services/session.service';
import { MovieService } from '../../core/services/movie.service';
import { AuthService } from '../../core/services/auth.service';

@Component({
  standalone: true,
  imports: [DatePipe, DecimalPipe, RouterLink, FormsModule],
  templateUrl: './reservation-flow.html',
  styleUrl: './client.scss',
})
export class ReservationFlowPage {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(ReservationService);
  private readonly sessionsApi = inject(SessionService);
  private readonly moviesApi = inject(MovieService);
  readonly auth = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly movie = signal<{
    id: number;
    title: string;
    posterUrl?: string | null;
    trailerUrl?: string | null;
    duration: number;
    genre: string;
    description?: string | null;
    releaseDate?: string;
    ageRating?: string;
    director?: string;
  } | null>(null);
  readonly sessions = signal<
    {
      id: number;
      dateTime: string;
      format: string;
      roomName: string;
      capacite: number;
      disponibles: number;
      complete: boolean;
    }[]
  >([]);
  readonly selectedSessionId = signal<number | null>(null);
  readonly seats = signal<AvailableSeat[]>([]);
  readonly selectedSeatIds = signal<number[]>([]);
  readonly quote = signal<ReservationQuote | null>(null);
  readonly reservation = signal<ReservationView | null>(null);
  readonly payment = signal<PaymentResult | null>(null);
  readonly history = signal<ReservationHistory[]>([]);
  readonly loading = signal(true);
  readonly loadingSeats = signal(false);
  readonly quoting = signal(false);
  readonly creating = signal(false);
  readonly paying = signal(false);
  readonly cancelling = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly age = signal(25);
  readonly student = signal(false);
  readonly cardNumber = signal('');
  readonly cardExpiry = signal('');
  readonly cardCvv = signal('');
  readonly cardHolder = signal('');
  readonly poster = (url: string | null | undefined, trailer?: string | null) =>
    posterSrc(url, trailer);
  readonly broken = onPosterError;

  /** Numéro de carte masqué pour l'aperçu décoratif : 4242 …42 42 → •••• 4242. */
  readonly maskedCard = computed(() => {
    const digits = this.cardNumber().replace(/\D/g, '');
    return digits.length >= 4 ? `•••• •••• •••• ${digits.slice(-4)}` : '•••• •••• •••• ••••';
  });
  readonly maskedExpiry = computed(() => this.cardExpiry() || '••/••');
  readonly maskedHolder = computed(
    () => this.cardHolder().trim().toUpperCase() || 'TITULAIRE DE LA CARTE',
  );

  readonly seatRows = computed(() => {
    const rows = new Map<string, AvailableSeat[]>();
    for (const seat of this.seats()) {
      const list = rows.get(seat.rangee) ?? [];
      list.push(seat);
      rows.set(seat.rangee, list);
    }
    return [...rows.entries()]
      .sort(([a], [b]) => a.localeCompare(b))
      .map(([row, seats]) => ({ row, seats: [...seats].sort((a, b) => a.numero - b.numero) }));
  });
  readonly journeyLabels = ['Film et séance', 'Choix des sièges', 'Paiement', 'Confirmation'];
  readonly sessionDates = computed(() => [
    ...new Set(this.sessions().map((s) => this.dateKey(s.dateTime))),
  ]);
  readonly activeDate = signal('');
  readonly sessionsForDate = computed(() => {
    const day = this.activeDate();
    return this.sessions().filter((s) => this.dateKey(s.dateTime) === day);
  });
  readonly selectedSession = computed(
    () => this.sessions().find((s) => s.id === this.selectedSessionId()) ?? null,
  );

  dateKey(dateTime: string): string {
    return dateTime.slice(0, 10);
  }

  selectDate(day: string): void {
    this.activeDate.set(day);
  }

  seatLabel(id: number): string {
    const seat = this.seats().find((s) => s.id === id);
    return seat ? `${seat.rangee}${seat.numero}` : '';
  }

  readonly step = computed(() => {
    if (this.reservation()?.statut === 'CONFIRMEE') return 4;
    if (this.reservation()?.statut === 'EN_ATTENTE') return 3;
    if (this.quote()) return 2;
    if (this.selectedSeatIds().length) return 2;
    return 1;
  });

  constructor() {
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      this.movie.set(null);
      this.sessions.set([]);
      this.selectedSessionId.set(null);
      this.seats.set([]);
      this.selectedSeatIds.set([]);
      this.quote.set(null);
      this.reservation.set(null);
      this.payment.set(null);
      this.history.set([]);
      this.loadMovie(Number(params.get('id')));
    });
    const preselected = Number(this.route.snapshot.queryParamMap.get('seance'));
    if (Number.isSafeInteger(preselected) && preselected > 0)
      this.selectedSessionId.set(preselected);
  }

  pickSession(id: number): void {
    if (this.reservation()) return;
    this.selectedSessionId.set(id);
    this.seats.set([]);
    this.selectedSeatIds.set([]);
    this.quote.set(null);
    this.error.set('');
    this.notice.set('');
    this.loadSeats(id);
  }

  toggleSeat(seat: AvailableSeat): void {
    if (!seat.disponible || this.reservation()) return;
    this.selectedSeatIds.update((ids) =>
      ids.includes(seat.id) ? ids.filter((id) => id !== seat.id) : [...ids, seat.id],
    );
    this.quote.set(null);
  }

  isSelected(id: number): boolean {
    return this.selectedSeatIds().includes(id);
  }

  /** Un siège sélectionné est VIP si son libellé figure parmi les sièges VIP du plan. */
  isVipLabel(label: string): boolean {
    return this.seats().some((s) => s.vip && `${s.rangee}${s.numero}` === label);
  }

  /** Libellés des sièges sélectionnés, pour l'affichage sous le plan. */
  readonly selectedLabels = computed(() => this.selectedSeatIds().map((id) => this.seatLabel(id)));
  readonly selectedVipCount = computed(
    () => this.selectedSeatIds().filter((id) => this.seats().find((s) => s.id === id)?.vip).length,
  );

  /** Vrai si la séance (données backend) contient au moins un siège VIP disponible. */
  readonly seatVipAvailable = computed(() => this.seats().some((s) => s.vip && s.disponible));

  estimate(): void {
    const sessionId = this.selectedSessionId();
    if (!sessionId || !this.selectedSeatIds().length) {
      this.error.set('Choisissez une séance et au moins un siège.');
      return;
    }
    this.quoting.set(true);
    this.error.set('');
    this.notice.set('');
    this.api
      .quote({
        sessionId,
        age: this.age(),
        justificatifEtudiantValide: this.student(),
        seatIds: this.selectedSeatIds(),
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (quote) => {
          this.quote.set(quote);
          this.quoting.set(false);
        },
        error: (error: unknown) => {
          this.error.set(this.apiError(error));
          this.quoting.set(false);
        },
      });
  }

  createReservation(): void {
    const sessionId = this.selectedSessionId();
    const quote = this.quote();
    if (!sessionId || !quote || this.creating()) return;
    const user = this.auth.user();
    const payload: ReservationPayload = {
      sessionId,
      nom: user?.name ?? 'Client',
      email: user?.email ?? '',
      age: this.age(),
      justificatifEtudiantValide: this.student(),
      seatIds: this.selectedSeatIds(),
    };
    this.creating.set(true);
    this.error.set('');
    this.notice.set('');
    this.api
      .create(payload)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (reservation) => {
          this.creating.set(false);
          this.reservation.set(reservation);
          this.quote.set(null);
          if (reservation.statut === 'CONFIRMEE') {
            this.notice.set('Paiement accepté immédiatement · votre ticket est prêt.');
          } else {
            this.notice.set(
              'Sièges bloqués pendant 5 minutes. Renseignez votre carte pour payer (simulation).',
            );
          }
          this.refresh(reservation.id);
          this.loadSeats(sessionId);
        },
        error: (error: unknown) => {
          this.error.set(this.apiError(error));
          this.creating.set(false);
        },
      });
  }

  pay(accepter: boolean): void {
    const reservation = this.reservation();
    if (!reservation || reservation.statut !== 'EN_ATTENTE' || this.paying()) return;
    this.paying.set(true);
    this.error.set('');
    this.notice.set('');
    this.api
      .pay(reservation.id, accepter)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (payment) => {
          this.paying.set(false);
          this.payment.set(payment);
          this.reservation.update((item) =>
            item
              ? { ...item, statut: payment.statutReservation, statutPaiement: payment.statut }
              : item,
          );
          if (payment.statutReservation === 'CONFIRMEE') {
            this.notice.set(
              `Paiement accepté · référence ${payment.reference ?? ''}. Votre ticket est prêt.`,
            );
          } else {
            this.notice.set('Paiement refusé par le simulateur. Vous pouvez réessayer ou annuler.');
          }
          this.refresh(reservation.id);
          this.loadSeats(reservation.sessionId);
        },
        error: (error: unknown) => {
          this.error.set(this.apiError(error));
          this.paying.set(false);
          this.refresh(reservation.id);
        },
      });
  }

  cancel(): void {
    const reservation = this.reservation();
    if (
      !reservation ||
      !['EN_ATTENTE', 'CONFIRMEE'].includes(reservation.statut) ||
      this.cancelling()
    )
      return;
    this.cancelling.set(true);
    this.error.set('');
    this.notice.set('');
    this.api
      .cancel(reservation.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => {
          this.cancelling.set(false);
          this.reservation.set(updated);
          this.notice.set(
            updated.statut === 'REMBOURSEE'
              ? 'Réservation annulée et paiement remboursé.'
              : 'Réservation annulée; les sièges sont libérés.',
          );
          this.refresh(updated.id);
          this.loadSeats(updated.sessionId);
        },
        error: (error: unknown) => {
          this.error.set(this.apiError(error));
          this.cancelling.set(false);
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

  seatLabels(reservation: ReservationView): string {
    return reservation.sieges.map((seat) => `${seat.rangee}${seat.numero}`).join(', ');
  }

  goToTicket(): void {
    void this.router.navigate(['/mes-reservations']);
  }

  /** Génère un fichier .txt avec les données réelles de la réservation confirmée. */
  downloadTicket(): void {
    const reservation = this.reservation();
    if (!reservation) return;
    const lines = [
      '════════════════════════════════════',
      '        CINEMAMANAGER — TICKET',
      '════════════════════════════════════',
      `Référence   : #${reservation.id}`,
      `Film        : ${reservation.film}`,
      `Séance      : ${reservation.dateSeance}`,
      `Salle       : ${reservation.salle ?? ''}`,
      `Projection  : ${reservation.format ?? ''}`,
      `Sièges      : ${this.seatLabels(reservation)}`,
      `Client      : ${reservation.client}`,
      `Total payé  : ${reservation.montantTotal} ${reservation.devise}`,
      `Statut      : ${reservation.statut}`,
      `Référence paiement : ${this.payment()?.reference ?? '-'}`,
      '════════════════════════════════════',
      'Simulation pédagogique — aucune transaction réelle.',
    ];
    const blob = new Blob([lines.join('\n')], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `cinemamanager-ticket-${reservation.id}.txt`;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  private loadMovie(id: number): void {
    if (!Number.isSafeInteger(id) || id < 1) {
      this.error.set('Film introuvable.');
      this.loading.set(false);
      return;
    }
    this.moviesApi
      .getMovieById(id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        switchMap((movie) => {
          this.movie.set({
            id: movie.id,
            title: movie.title,
            posterUrl: movie.posterUrl ?? null,
            trailerUrl: movie.trailerUrl ?? null,
            duration: movie.duration,
            genre: movie.genre,
            description: movie.description ?? null,
            releaseDate: movie.releaseDate,
            ageRating: movie.ageRating,
            director: movie.director,
          });
          return this.sessionsApi.getSessionsByMovie(id);
        }),
      )
      .subscribe({
        next: (sessions) => {
          const now = Date.now();
          this.sessions.set(
            sessions
              .filter((session) => new Date(session.dateTime).getTime() >= now)
              .sort((a, b) => a.dateTime.localeCompare(b.dateTime))
              .map((session) => ({
                id: session.id,
                dateTime: session.dateTime,
                format: session.format,
                roomName: session.room.name,
                capacite: session.room.capacity,
                disponibles: session.room.capacity,
                complete: false,
              })),
          );
          this.loading.set(false);
          const days = [
            ...new Set(
              sessions
                .filter((session) => new Date(session.dateTime).getTime() >= now)
                .map((session) => session.dateTime.slice(0, 10)),
            ),
          ].sort();
          this.activeDate.set(days[0] ?? '');
          const preselected = Number(this.route.snapshot.queryParamMap.get('seance'));
          if (
            Number.isSafeInteger(preselected) &&
            preselected > 0 &&
            sessions.some((session) => session.id === preselected)
          ) {
            this.pickSession(preselected);
          }
        },
        error: () => {
          this.error.set('Impossible de charger ce film.');
          this.loading.set(false);
        },
      });
  }

  private loadSeats(sessionId: number): void {
    this.loadingSeats.set(true);
    this.api
      .getAvailableSeats(sessionId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (seats) => {
          this.seats.set(seats);
          this.loadingSeats.set(false);
        },
        error: (error: unknown) => {
          this.error.set(this.apiError(error));
          this.loadingSeats.set(false);
        },
      });
  }

  private refresh(id: number): void {
    this.api
      .history(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (history) => this.history.set(history),
        error: () => {
          /* silencieux */
        },
      });
  }

  private apiError(error: unknown): string {
    const body = (error as { error?: { message?: string; error?: string } })?.error;
    return body?.message || body?.error || 'Le backend est indisponible. Vérifiez sa connexion.';
  }
}
