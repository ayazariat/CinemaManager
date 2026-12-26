import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { SessionPayload, SessionView } from '../models/session';

export interface Occupancy {
  sessionId: number;
  capacite: number;
  occupees: number;
  disponibles: number;
  tauxRemplissage: number;
  complete: boolean;
}

@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/sessions`;

  getSessions(): Observable<SessionView[]> { return this.http.get<SessionView[]>(this.url); }
  getSessionById(id: number): Observable<SessionView> { return this.http.get<SessionView>(`${this.url}/${id}`); }
  createSession(session: SessionPayload): Observable<SessionView> {
    return this.http.post<SessionView>(this.url, session);
  }
  deleteSession(id: number): Observable<void> { return this.http.delete<void>(`${this.url}/${id}`); }
  occupancy(): Observable<Occupancy[]> { return this.http.get<Occupancy[]>(`${environment.apiUrl}/admin/remplissage`); }
  getSessionsByMovie(movieId: number): Observable<SessionView[]> {
    return this.http.get<SessionView[]>(`${this.url}/by-movie/${movieId}`);
  }
  getSessionsByRoom(roomId: number): Observable<SessionView[]> {
    return this.http.get<SessionView[]>(`${this.url}/by-room/${roomId}`);
  }
  getSessionsByDate(date: string): Observable<SessionView[]> {
    return this.http.get<SessionView[]>(this.url, { params: new HttpParams().set('date', date) });
  }
  getOccupancy(): Observable<SessionOccupancy[]> {
    return this.http.get<SessionOccupancy[]>(`${environment.apiUrl}/admin/remplissage`);
  }
}

export interface SessionOccupancy {
  sessionId: number;
  capacite: number;
  occupees: number;
  disponibles: number;
  tauxRemplissage: number;
  complete: boolean;
}
