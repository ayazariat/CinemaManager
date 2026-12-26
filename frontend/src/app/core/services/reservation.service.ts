import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AvailableSeat, PaymentResult, ReservationHistory, ReservationPayload, ReservationQuote, ReservationView } from '../models/reservation';

@Injectable({ providedIn: 'root' })
export class ReservationService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}`;

  getAvailableSeats(sessionId: number): Observable<AvailableSeat[]> {
    return this.http.get<AvailableSeat[]>(`${this.base}/sessions/${sessionId}/sieges/disponibles`);
  }
  getSessionReservations(sessionId: number): Observable<ReservationView[]> {
    return this.http.get<ReservationView[]>(`${this.base}/sessions/${sessionId}/reservations`);
  }
  quote(payload: Pick<ReservationPayload, 'sessionId' | 'age' | 'justificatifEtudiantValide' | 'seatIds'>): Observable<ReservationQuote> {
    return this.http.post<ReservationQuote>(`${this.base}/tarifs/estimation`, payload);
  }
  create(payload: ReservationPayload): Observable<ReservationView> {
    return this.http.post<ReservationView>(`${this.base}/reservations`, payload);
  }
  pay(id: number, simulerAcceptation = true): Observable<PaymentResult> {
    return this.http.post<PaymentResult>(`${this.base}/reservations/${id}/paiement`, { simulerAcceptation });
  }
  mine(): Observable<ReservationView[]> {
    return this.http.get<ReservationView[]>(`${this.base}/mes-reservations`);
  }
  getPayment(id: number): Observable<PaymentResult> {
    return this.http.get<PaymentResult>(`${this.base}/reservations/${id}/paiement`);
  }
  getById(id: number): Observable<ReservationView> {
    return this.http.get<ReservationView>(`${this.base}/reservations/${id}`);
  }
  cancel(id: number): Observable<ReservationView> {
    return this.http.post<ReservationView>(`${this.base}/reservations/${id}/annulation`, { acteur: 'ESPACE_ADMIN' });
  }
  refund(id: number): Observable<ReservationView> {
    return this.http.post<ReservationView>(`${this.base}/reservations/${id}/remboursement`, { acteur: 'ESPACE_ADMIN' });
  }
  history(id: number): Observable<ReservationHistory[]> {
    return this.http.get<ReservationHistory[]>(`${this.base}/reservations/${id}/historique`);
  }
}
