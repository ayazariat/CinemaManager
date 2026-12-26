import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Room, RoomPayload } from '../models/room';

@Injectable({ providedIn: 'root' })
export class RoomService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/rooms`;

  getRooms(): Observable<Room[]> { return this.http.get<Room[]>(this.url); }
  getRoomById(id: number): Observable<Room> { return this.http.get<Room>(`${this.url}/${id}`); }
  createRoom(room: RoomPayload): Observable<Room> { return this.http.post<Room>(this.url, room); }
  updateRoom(id: number, room: RoomPayload): Observable<Room> { return this.http.put<Room>(`${this.url}/${id}`, room); }
  deleteRoom(id: number): Observable<void> { return this.http.delete<void>(`${this.url}/${id}`); }
}
