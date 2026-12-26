import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { onPosterError, posterSrc, trailerView } from '../../core/media';
import { Movie } from '../../core/models/movie';
import { SessionView } from '../../core/models/session';
import { MovieService } from '../../core/services/movie.service';
import { SessionService } from '../../core/services/session.service';

@Component({
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './home.html',
  styleUrl: './client.scss',
})
export class ClientHomePage {
  private readonly moviesApi = inject(MovieService);
  private readonly sessionsApi = inject(SessionService);
  private readonly sanitizer = inject(DomSanitizer);
  readonly loading = signal(true);
  readonly movies = signal<Movie[]>([]);
  readonly sessions = signal<SessionView[]>([]);
  readonly error = signal('');
  readonly poster = (url: string | null | undefined, trailer?: string | null) =>
    posterSrc(url, trailer);
  readonly broken = onPosterError;
  readonly playing = computed(() =>
    this.movies()
      .filter((movie) => movie.releaseDate <= this.today() && this.hasSession(movie.id))
      .slice(0, 8),
  );
  readonly upcoming = computed(() =>
    this.movies()
      .filter((movie) => movie.releaseDate > this.today())
      .slice(0, 4),
  );
  readonly recent = computed(() => [...this.movies()].sort((a, b) => b.id - a.id).slice(0, 4));
  readonly nextShows = computed(() =>
    this.sessions()
      .filter((session) => new Date(session.dateTime).getTime() >= Date.now())
      .sort((a, b) => a.dateTime.localeCompare(b.dateTime))
      .slice(0, 6),
  );

  readonly featuredTrailerMovie = computed(
    () =>
      this.movies().find((movie) => this.trailerView(movie.trailerUrl).kind === 'youtube') ?? null,
  );
  readonly featuredPoster = computed(() => {
    const movie = this.featuredTrailerMovie();
    if (!movie) return null;
    return this.poster(movie.posterUrl, movie.trailerUrl);
  });
  readonly featuredTrailer = computed(() =>
    this.trailerView(this.featuredTrailerMovie()?.trailerUrl),
  );
  readonly sanitizedTrailerUrl = computed<SafeResourceUrl | null>(() => {
    const video = this.featuredTrailer();
    return video.kind === 'youtube'
      ? this.sanitizer.bypassSecurityTrustResourceUrl(video.src)
      : null;
  });
  readonly trailerOpen = signal(false);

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
        this.error.set('Le catalogue est momentanément indisponible.');
        this.loading.set(false);
      },
    });
  }

  openTrailer(): void {
    this.trailerOpen.set(true);
  }

  closeTrailer(event?: Event): void {
    event?.preventDefault();
    this.trailerOpen.set(false);
  }

  hasSession(movieId: number): boolean {
    return this.sessions().some((session) => session.movie.id === movieId);
  }

  sessionTime(session: SessionView): string {
    return session.dateTime;
  }

  private trailerView(url: string | null | undefined) {
    return trailerView(url);
  }

  private today(): string {
    return new Date().toISOString().slice(0, 10);
  }
}
