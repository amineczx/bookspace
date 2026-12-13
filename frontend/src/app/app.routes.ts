import { Routes } from '@angular/router';

import { authGuard } from './auth/auth.guard';
import { staffGuard } from './auth/role.guard';
import { Login } from './pages/login/login';
import { Register } from './pages/register/register';

export const routes: Routes = [
  { path: 'login', component: Login, title: 'Connexion - BookSpace' },
  { path: 'register', component: Register, title: 'Inscription - BookSpace' },
  {
    path: '',
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'rooms' },
      {
        path: 'rooms',
        title: 'Salles - BookSpace',
        loadComponent: () => import('./pages/rooms/rooms').then((m) => m.Rooms),
      },
      {
        path: 'rooms/:id',
        title: 'Planning - BookSpace',
        loadComponent: () => import('./pages/room-detail/room-detail').then((m) => m.RoomDetail),
      },
      {
        path: 'calendar',
        title: 'Calendrier - BookSpace',
        loadComponent: () => import('./pages/calendar/calendar').then((m) => m.Calendar),
      },
      {
        path: 'my-bookings',
        title: 'Mes réservations - BookSpace',
        loadComponent: () => import('./pages/my-bookings/my-bookings').then((m) => m.MyBookings),
      },
      {
        path: 'admin',
        canActivate: [staffGuard],
        children: [
          { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
          {
            path: 'dashboard',
            title: 'Tableau de bord - BookSpace',
            loadComponent: () => import('./pages/admin/dashboard').then((m) => m.Dashboard),
          },
          {
            path: 'rooms',
            title: 'Gestion des salles - BookSpace',
            loadComponent: () => import('./pages/admin/admin-rooms').then((m) => m.AdminRooms),
          },
          {
            path: 'bookings',
            title: 'Toutes les réservations - BookSpace',
            loadComponent: () =>
              import('./pages/admin/admin-bookings').then((m) => m.AdminBookings),
          },
        ],
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
