import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Movie, MoviePayload } from '../models/movie';

@Injectable({ providedIn: 'root' })
export class MovieService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/movies`;

  getMovies(): Observable<Movie[]> { return this.http.get<Movie[]>(this.url); }
  getMovieById(id: number): Observable<Movie> { return this.http.get<Movie>(`${this.url}/${id}`); }
  createMovie(movie: MoviePayload): Observable<Movie> { return this.http.post<Movie>(this.url, movie); }
  updateMovie(id: number, movie: MoviePayload): Observable<Movie> { return this.http.put<Movie>(`${this.url}/${id}`, movie); }
  deleteMovie(id: number): Observable<void> { return this.http.delete<void>(`${this.url}/${id}`); }
}
