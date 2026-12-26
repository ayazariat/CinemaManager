export interface Movie {
  id: number;
  title: string;
  director: string;
  duration: number;
  genre: string;
  ageRating: string;
  releaseDate: string;
  description?: string | null;
  posterUrl?: string | null;
  trailerUrl?: string | null;
}

export type MoviePayload = Omit<Movie, 'id'>;
