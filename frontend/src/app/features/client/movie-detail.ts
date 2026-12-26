import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { onPosterError, posterSrc, trailerView } from '../../core/media';
import { Movie } from '../../core/models/movie';
import { SessionView } from '../../core/models/session';
import { MovieService } from '../../core/services/movie.service';
import { SessionService } from '../../core/services/session.service';

@Component({
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './movie-detail.html',
  styleUrl: './client.scss',
})
export class MovieDetailPage {
  private readonly route = inject(ActivatedRoute);
  private readonly sanitizer = inject(DomSanitizer);
  private readonly moviesApi = inject(MovieService);
  private readonly sessionsApi = inject(SessionService);
  readonly movie = signal<Movie | null>(null);
  readonly sessions = signal<SessionView[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly poster = (url: string | null | undefined, trailer?: string | null) => posterSrc(url, trailer);
  readonly broken = onPosterError;

  constructor() {
    this.route.paramMap.subscribe((params) => this.load(Number(params.get('id'))));
  }

  trailer(): { kind: 'none' | 'youtube' | 'file'; src: string } {
    return trailerView(this.movie()?.trailerUrl);
  }

  sanitizedTrailer(): SafeResourceUrl | null {
    const video = this.trailer();
    return video.kind === 'none' ? null : this.sanitizer.bypassSecurityTrustResourceUrl(video.src);
  }

  hasFutureSessions(): boolean {
    return this.sessions().some((session) => !this.isPast(session.dateTime));
  }

  isPast(dateTime: string): boolean {
    return new Date(dateTime).getTime() < Date.now();
  }

  private load(id: number): void {
    if (!Number.isSafeInteger(id) || id < 1) {
      this.error.set('Film introuvable.');
      this.loading.set(false);
      return;
    }
    this.loading.set(true);
    this.error.set('');
    forkJoin({
      movie: this.moviesApi.getMovieById(id),
      sessions: this.sessionsApi.getSessionsByMovie(id),
    }).subscribe({
      next: (data) => {
        this.movie.set(data.movie);
        this.sessions.set(data.sessions);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Impossible de charger ce film. Vérifiez la connexion au backend.');
        this.loading.set(false);
      },
    });
  }
}
