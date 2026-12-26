import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { onPosterError, posterSrc } from '../../core/media';
import { Movie } from '../../core/models/movie';
import { SessionView } from '../../core/models/session';
import { MovieService } from '../../core/services/movie.service';
import { SessionService } from '../../core/services/session.service';

@Component({
  standalone: true,
  imports: [RouterLink],
  templateUrl: './catalog.html',
  styleUrl: './client.scss',
})
export class CatalogPage {
  private readonly moviesApi = inject(MovieService);
  private readonly sessionsApi = inject(SessionService);
  readonly movies = signal<Movie[]>([]);
  readonly sessions = signal<SessionView[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly search = signal('');
  readonly genre = signal('');
  readonly availability = signal('');
  readonly sort = signal('title');
  readonly poster = (url: string | null | undefined, trailer?: string | null) =>
    posterSrc(url, trailer);
  readonly broken = onPosterError;
  readonly genres = computed(() => [...new Set(this.movies().map((movie) => movie.genre))].sort());
  readonly visible = computed(() => {
    const query = this.search().trim().toLocaleLowerCase();
    const bookable = new Set(
      this.sessions()
        .filter((session) => new Date(session.dateTime).getTime() >= Date.now())
        .map((session) => session.movie.id),
    );
    const rows = this.movies().filter(
      (movie) =>
        (!query ||
          `${movie.title} ${movie.director} ${movie.genre}`.toLocaleLowerCase().includes(query)) &&
        (!this.genre() || movie.genre === this.genre()) &&
        (this.availability() !== 'disponible' || bookable.has(movie.id)) &&
        (this.availability() !== 'bientot' || movie.releaseDate > this.today()),
    );
    return [...rows].sort((a, b) => {
      if (this.sort() === 'recent') return b.id - a.id;
      if (this.sort() === 'date') return b.releaseDate.localeCompare(a.releaseDate);
      return a.title.localeCompare(b.title, 'fr');
    });
  });

  constructor() {
    forkJoin({
      movies: this.moviesApi.getMovies(),
      sessions: this.sessionsApi.getSessions(),
    }).subscribe({
      next: (data) => {
        this.movies.set(data.movies);
        this.sessions.set(data.sessions);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Impossible de charger les films.');
        this.loading.set(false);
      },
    });
  }

  bookable(id: number): boolean {
    return this.sessions().some(
      (session) => session.movie.id === id && new Date(session.dateTime).getTime() >= Date.now(),
    );
  }
  setSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
  }
  setGenre(event: Event): void {
    this.genre.set((event.target as HTMLSelectElement).value);
  }
  setAvailability(event: Event): void {
    this.availability.set((event.target as HTMLSelectElement).value);
  }
  setSort(event: Event): void {
    this.sort.set((event.target as HTMLSelectElement).value);
  }
  private today(): string {
    return new Date().toISOString().slice(0, 10);
  }
}
