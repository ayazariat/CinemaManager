import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  { path: 'login', loadComponent: () => import('./features/auth/login').then((m) => m.LoginPage) },
  {
    path: 'dashboard',
    canActivate: [authGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.DashboardPage),
  },
  {
    path: 'movies',
    canActivate: [authGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () => import('./features/movies/movies').then((m) => m.MoviesPage),
  },
  {
    path: 'rooms',
    canActivate: [authGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () => import('./features/rooms/rooms').then((m) => m.RoomsPage),
  },
  {
    path: 'sessions',
    canActivate: [authGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () => import('./features/sessions/sessions').then((m) => m.SessionsPage),
  },
  {
    path: 'admin/reservations',
    canActivate: [authGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () =>
      import('./features/admin-reservations/admin-reservations').then(
        (m) => m.AdminReservationsPage,
      ),
  },
  {
    path: 'admin/utilisateurs',
    canActivate: [authGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () => import('./features/admin-users/admin-users').then((m) => m.AdminUsersPage),
  },
  {
    path: 'films',
    canActivate: [authGuard],
    data: { roles: ['CLIENT'] },
    loadComponent: () => import('./features/client/home').then((m) => m.ClientHomePage),
  },
  {
    path: 'films/catalogue',
    canActivate: [authGuard],
    data: { roles: ['CLIENT'] },
    loadComponent: () => import('./features/client/catalog').then((m) => m.CatalogPage),
  },
  {
    path: 'films/:id',
    canActivate: [authGuard],
    data: { roles: ['CLIENT'] },
    loadComponent: () => import('./features/client/movie-detail').then((m) => m.MovieDetailPage),
  },
  {
    path: 'reserver/:id',
    canActivate: [authGuard],
    data: { roles: ['CLIENT'] },
    loadComponent: () =>
      import('./features/client/reservation-flow').then((m) => m.ReservationFlowPage),
  },
  {
    path: 'mes-reservations',
    canActivate: [authGuard],
    data: { roles: ['CLIENT'] },
    loadComponent: () =>
      import('./features/client/my-reservations').then((m) => m.MyReservationsPage),
  },
  { path: '**', redirectTo: 'login' },
];
