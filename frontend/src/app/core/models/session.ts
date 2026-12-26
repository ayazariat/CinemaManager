import { Movie } from './movie';
import { Room } from './room';

export type SessionFormat = 'VF' | 'VO' | '3D';

export interface SessionView {
  id: number;
  movie: Pick<Movie, 'id' | 'title' | 'duration' | 'genre' | 'ageRating' | 'releaseDate'>;
  room: Pick<Room, 'id' | 'name' | 'capacity'>;
  dateTime: string;
  format: SessionFormat;
  endDateTime: string;
}

export interface SessionPayload {
  movieId: number;
  roomId: number;
  dateTime: string;
  format: SessionFormat;
}
