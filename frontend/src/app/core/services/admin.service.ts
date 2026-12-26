import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ReservationView } from '../models/reservation';

export interface DashboardStats {
  films: number;
  salles: number;
  seances: number;
  reservations: number;
  utilisateurs: number;
  confirmees: number;
  annulees: number;
  enAttente: number;
  remboursees: number;
  dernieres: ReservationView[];
}

export interface UserAccountView {
  id: number;
  email: string;
  name: string;
  role: 'ADMIN' | 'CLIENT';
  enabled: boolean;
  createdAt: string;
  reservations: number;
}

export type UserAccountPayload = {
  email: string;
  name: string;
  password: string | null;
  role: 'ADMIN' | 'CLIENT';
  enabled: boolean;
};

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  dashboard(): Observable<DashboardStats> { return this.http.get<DashboardStats>(`${this.base}/admin/tableau-de-bord`); }
  users(recherche = '', role = ''): Observable<UserAccountView[]> {
    let params = new HttpParams();
    if (recherche.trim()) params = params.set('recherche', recherche.trim());
    if (role) params = params.set('role', role);
    return this.http.get<UserAccountView[]>(`${this.base}/admin/utilisateurs`, { params });
  }
  createUser(payload: UserAccountPayload): Observable<UserAccountView> { return this.http.post<UserAccountView>(`${this.base}/admin/utilisateurs`, payload); }
  updateUser(id: number, payload: UserAccountPayload): Observable<UserAccountView> { return this.http.put<UserAccountView>(`${this.base}/admin/utilisateurs/${id}`, payload); }
  deleteUser(id: number): Observable<void> { return this.http.delete<void>(`${this.base}/admin/utilisateurs/${id}`); }
}
