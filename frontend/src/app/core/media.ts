export const FALLBACK_POSTER = 'poster-fallback.svg';

export function youtubeId(url: string | null | undefined): string | null {
  const match = (url ?? '').match(
    /(?:youtube\.com\/(?:watch\?v=|embed\/|shorts\/)|youtu\.be\/)([\w-]{6,})/,
  );
  return match ? match[1] : null;
}

/**
 * Renvoie la meilleure image disponible pour un film :
 * l'affiche saisie, sinon la vignette YouTube de sa bande-annonce,
 * sinon l'affiche de substitution locale.
 */
export function posterSrc(
  posterUrl: string | null | undefined,
  trailerUrl?: string | null,
): string {
  const poster = posterUrl?.trim() ?? '';
  if (poster) return poster;
  const id = youtubeId(trailerUrl);
  return id ? `https://i.ytimg.com/vi/${id}/hqdefault.jpg` : FALLBACK_POSTER;
}

export function onPosterError(event: Event): void {
  const image = event.target as HTMLImageElement;
  if (image.src.endsWith(FALLBACK_POSTER)) return;
  image.src = FALLBACK_POSTER;
}

export function trailerView(url: string | null | undefined): {
  kind: 'none' | 'youtube' | 'file';
  src: string;
} {
  const value = url?.trim() ?? '';
  if (!value) return { kind: 'none', src: '' };
  const id = youtubeId(value);
  if (id) return { kind: 'youtube', src: `https://www.youtube.com/embed/${id}` };
  return { kind: 'file', src: value };
}
