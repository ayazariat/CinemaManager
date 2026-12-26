import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Movie, MoviePayload } from '../../core/models/movie';
import { MovieService } from '../../core/services/movie.service';

const COMMON_GENRES = [
  'Action', 'Animation', 'Aventure', 'Biographie', 'Comédie', 'Documentaire',
  'Drame', 'Fantastique', 'Horreur', 'Policier', 'Romance', 'Science-fiction', 'Thriller',
];
const COMMON_AGE_RATINGS = [
  'Tous publics', 'Déconseillé aux moins de 10 ans', 'Interdit aux moins de 12 ans',
  'Interdit aux moins de 16 ans', 'Interdit aux moins de 18 ans',
];

@Component({
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './movies.html',
  styleUrl: './movies.scss',
})
export class MoviesPage {
  private readonly api = inject(MovieService);
  private readonly fb = inject(FormBuilder);
  readonly movies = signal<Movie[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly search = signal('');
  readonly genre = signal('');
  readonly editorOpen = signal(false);
  readonly editingId = signal<number | null>(null);
  readonly selected = signal<Movie | null>(null);
  readonly genres = computed(() => [...new Set(this.movies().map((movie) => movie.genre))].sort());
  readonly genreOptions = computed(() => [...new Set([...COMMON_GENRES, ...this.movies().map((movie) => movie.genre)])].sort());
  readonly ageRatingOptions = computed(() => [...new Set([...COMMON_AGE_RATINGS, ...this.movies().map((movie) => movie.ageRating)])]);
  readonly filtered = computed(() => {
    const query = this.search().trim().toLocaleLowerCase();
    return this.movies().filter((movie) =>
      (!query || `${movie.title} ${movie.director}`.toLocaleLowerCase().includes(query))
      && (!this.genre() || movie.genre === this.genre()));
  });
  readonly form = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.maxLength(120)]],
    director: ['', [Validators.required, Validators.maxLength(100)]],
    duration: [90, [Validators.required, Validators.min(1)]],
    genre: ['', [Validators.required, Validators.maxLength(60)]],
    ageRating: ['', [Validators.required, Validators.maxLength(40)]],
    releaseDate: ['', Validators.required],
    description: ['', Validators.maxLength(2000)],
    posterUrl: ['', Validators.maxLength(500)],
    trailerUrl: ['', Validators.maxLength(500)],
  });

  constructor() { this.load(); }

  load(): void {
    this.loading.set(true); this.error.set('');
    this.api.getMovies().subscribe({
      next: (movies) => { this.movies.set(movies); this.loading.set(false); },
      error: (error: unknown) => { this.error.set(this.apiError(error)); this.loading.set(false); },
    });
  }

  openCreate(): void {
    this.editingId.set(null); this.selected.set(null); this.success.set(''); this.error.set('');
    this.form.reset({ title: '', director: '', duration: 90, genre: '', ageRating: '', releaseDate: '', description: '', posterUrl: '', trailerUrl: '' });
    this.editorOpen.set(true);
  }

  openEdit(movie: Movie): void {
    this.editingId.set(movie.id); this.selected.set(null); this.success.set(''); this.error.set('');
    this.form.reset({ title: movie.title, director: movie.director, duration: movie.duration,
      genre: movie.genre, ageRating: movie.ageRating, releaseDate: movie.releaseDate,
      description: movie.description ?? '', posterUrl: movie.posterUrl ?? '', trailerUrl: movie.trailerUrl ?? '' });
    this.editorOpen.set(true);
  }

  save(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.saving()) return;
    const raw = this.form.getRawValue();
    this.error.set('');
    if (!this.validMedia(raw.posterUrl, 'affiche') || !this.validMedia(raw.trailerUrl, 'bande-annonce')) return;
    this.saving.set(true);
    const payload = { ...raw, description: raw.description.trim(), posterUrl: raw.posterUrl.trim() || null, trailerUrl: raw.trailerUrl.trim() || null } as MoviePayload;
    const id = this.editingId();
    const request = id === null ? this.api.createMovie(payload) : this.api.updateMovie(id, payload);
    request.subscribe({
      next: () => {
        this.saving.set(false); this.editorOpen.set(false);
        this.success.set(id === null ? 'Film ajouté au catalogue.' : 'Film modifié.');
        this.load();
      },
      error: (error: unknown) => { this.saving.set(false); this.error.set(this.apiError(error)); },
    });
  }

  delete(movie: Movie): void {
    if (!window.confirm(`Supprimer « ${movie.title} » ?`)) return;
    this.error.set(''); this.success.set('');
    this.api.deleteMovie(movie.id).subscribe({
      next: () => { this.success.set('Film supprimé.'); this.load(); },
      error: (error: unknown) => this.error.set(this.apiError(error)),
    });
  }

  setSearch(event: Event): void { this.search.set((event.target as HTMLInputElement).value); }
  setGenre(event: Event): void { this.genre.set((event.target as HTMLSelectElement).value); }
  closeEditor(): void { if (!this.saving()) this.editorOpen.set(false); }
  hideBroken(event: Event): void { (event.target as HTMLImageElement).style.display = 'none'; }
  private validMedia(value: string, label: string): boolean {
    const url = value.trim();
    if (!url) return true;
    if (/^https?:\/\/\S+$/i.test(url)) return true;
    this.error.set(`L'adresse de ${label} doit commencer par http:// ou https://.`);
    return false;
  }
  private apiError(error: unknown): string {
    return (error as { error?: { message?: string } })?.error?.message
      || 'Impossible de communiquer avec le backend. Vérifiez qu’il est démarré.';
  }
}
