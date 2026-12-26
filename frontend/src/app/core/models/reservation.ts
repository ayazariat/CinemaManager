export type ClientCategory = 'ENFANT' | 'ETUDIANT' | 'ADULTE' | 'SENIOR';
export type ReservationStatus = 'EN_ATTENTE' | 'CONFIRMEE' | 'ANNULEE' | 'REMBOURSEE' | 'EXPIREE';
export type PaymentStatus = 'NON_PAYE' | 'REFUSE' | 'PAYE' | 'REMBOURSE';

export interface AvailableSeat {
  id: number;
  rangee: string;
  numero: number;
  vip: boolean;
  disponible: boolean;
}

export interface SeatPrice {
  seatId: number;
  rangee: string;
  numero: number;
  vip: boolean;
  tarifBase: number;
  surcharge3D: number;
  surchargeVIP: number;
  surchargeWeekend: number;
  total: number;
}

export interface ReservationQuote {
  sessionId: number;
  categorieClient: ClientCategory;
  devise: string;
  totalBase: number;
  totalSurcharge3D: number;
  totalSurchargeVIP: number;
  totalSurchargeWeekend: number;
  total: number;
  sieges: SeatPrice[];
}

export interface ReservationPayload {
  sessionId: number;
  nom: string;
  email: string;
  age: number;
  justificatifEtudiantValide: boolean;
  seatIds: number[];
  acteur?: string;
}

export interface ReservationView {
  id: number;
  sessionId: number;
  film: string;
  dateSeance: string;
  client: string;
  email: string;
  age: number;
  categorie: ClientCategory;
  statut: ReservationStatus;
  statutPaiement: PaymentStatus;
  montantTotal: number;
  devise: string;
  creeLe: string;
  expireLe: string | null;
  sieges: SeatPrice[];
  salle?: string | null;
  format?: string | null;
}

export interface PaymentResult {
  id: number;
  reservationId: number;
  montant: number;
  devise: string;
  statut: PaymentStatus;
  statutReservation: ReservationStatus;
  payeLe: string | null;
  rembourseLe: string | null;
  reference: string | null;
}

export interface ReservationHistory {
  id: number;
  reservationId: number;
  ancienEtat: ReservationStatus | null;
  nouvelEtat: ReservationStatus;
  dateTransition: string;
  acteur: string;
}
