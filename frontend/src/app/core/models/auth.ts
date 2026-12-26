export type AccountRole = 'CLIENT' | 'EMPLOYEE' | 'ADMIN';

export interface AuthUser {
  id: number;
  email: string;
  name: string;
  role: AccountRole;
}

export interface AuthResponse {
  token: string;
  user: AuthUser;
}

export interface LoginPayload { email: string; password: string; }
export interface RegisterPayload extends LoginPayload { name: string; }
