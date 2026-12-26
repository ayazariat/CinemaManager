import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { Movie } from '../../core/models/movie';
import { Room } from '../../core/models/room';
import { SessionFormat, SessionPayload, SessionView } from '../../core/models/session';
import { MovieService } from '../../core/services/movie.service';
import { RoomService } from '../../core/services/room.service';
import { SessionService } from '../../core/services/session.service';

@Component({
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule],
  templateUrl: './sessions.html',
  styleUrl: './sessions.scss',
})
export class SessionsPage {
  private readonly sessionsApi = inject(SessionService);
  private readonly moviesApi = inject(MovieService);
  private readonly roomsApi = inject(RoomService);
  private readonly fb = inject(FormBuilder);
  readonly sessions = signal<SessionView[]>([]);
  readonly movies = signal<Movie[]>([]);
  readonly rooms = signal<Room[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly editorOpen = signal(false);
  readonly selected = signal<SessionView | null>(null);
  readonly movieFilter = signal('');
  readonly roomFilter = signal('');
  readonly dateFilter = signal('');
  readonly formats: SessionFormat[] = ['VF', 'VO', '3D'];
  get releaseDateMinimum(): string {
    const movieId = Number(this.form.controls.movieId.value);
    return this.movies().find((movie) => movie.id === movieId)?.releaseDate ?? '';
  }
  readonly filtered = computed(() => this.sessions().filter((session) =>
    (!this.movieFilter() || String(session.movie.id) === this.movieFilter())
    && (!this.roomFilter() || String(session.room.id) === this.roomFilter())
    && (!this.dateFilter() || session.dateTime.slice(0, 10) === this.dateFilter()))
    .sort((a, b) => a.dateTime.localeCompare(b.dateTime)));
  readonly form = this.fb.nonNullable.group({
    movieId: ['', Validators.required],
    roomId: ['', Validators.required],
    dateTime: ['', Validators.required],
    format: ['VF' as SessionFormat, Validators.required],
  });

  constructor() { this.load(); }

  load(): void {
    this.loading.set(true); this.error.set('');
    forkJoin({ sessions: this.sessionsApi.getSessions(), movies: this.moviesApi.getMovies(), rooms: this.roomsApi.getRooms() }).subscribe({
      next: (data) => { this.sessions.set(data.sessions); this.movies.set(data.movies); this.rooms.set(data.rooms); this.loading.set(false); },
      error: (error: unknown) => { this.error.set(this.apiError(error)); this.loading.set(false); },
    });
  }

  openCreate(): void {
    this.success.set(''); this.error.set('');
    this.form.reset({ movieId: '', roomId: '', dateTime: '', format: 'VF' });
    this.editorOpen.set(true);
  }

  save(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.saving()) return;
    const value = this.form.getRawValue();
    const payload: SessionPayload = {
      movieId: Number(value.movieId), roomId: Number(value.roomId),
      dateTime: value.dateTime, format: value.format,
    };
    if (!Number.isSafeInteger(payload.movieId) || !Number.isSafeInteger(payload.roomId)) {
      this.error.set('Sélectionnez un film et une salle valides.'); return;
    }
    const selectedMovie = this.movies().find((movie) => movie.id === payload.movieId);
    if (selectedMovie && payload.dateTime.slice(0, 10) < selectedMovie.releaseDate) {
      this.error.set(`La séance doit être programmée à partir de la sortie du film (${selectedMovie.releaseDate}).`);
      return;
    }
    this.saving.set(true); this.error.set('');
    this.sessionsApi.createSession(payload).subscribe({
      next: () => { this.saving.set(false); this.editorOpen.set(false); this.success.set('Séance programmée.'); this.load(); },
      error: (error: unknown) => { this.saving.set(false); this.error.set(this.apiError(error)); },
    });
  }

  setMovieFilter(event: Event): void { this.movieFilter.set((event.target as HTMLSelectElement).value); }
  setRoomFilter(event: Event): void { this.roomFilter.set((event.target as HTMLSelectElement).value); }
  setDateFilter(event: Event): void { this.dateFilter.set((event.target as HTMLInputElement).value); }
  clearFilters(): void { this.movieFilter.set(''); this.roomFilter.set(''); this.dateFilter.set(''); }
  closeEditor(): void { if (!this.saving()) this.editorOpen.set(false); }

  private apiError(error: unknown): string {
    const body = (error as { error?: { message?: string; error?: string } })?.error;
    return body?.message || body?.error || 'Impossible de communiquer avec le backend. Vérifiez qu’il est démarré.';
  }
}
