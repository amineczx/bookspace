import { Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { AuthService, Role } from './auth/auth.service';
import { NotifyService } from './core/notify.service';
import { RealtimeService } from './core/realtime.service';

const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrateur',
  MANAGER: 'Manager',
  USER: 'Utilisateur',
};

@Component({
  selector: 'app-root',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatToolbarModule,
  ],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly roleLabels = ROLE_LABELS;

  protected readonly links = [
    { path: '/rooms', label: 'Salles', icon: 'meeting_room' },
    { path: '/calendar', label: 'Calendrier', icon: 'calendar_month' },
    { path: '/my-bookings', label: 'Mes réservations', icon: 'event_available' },
  ];
  protected readonly adminLinks = [
    { path: '/admin/dashboard', label: 'Tableau de bord', icon: 'bar_chart' },
    { path: '/admin/rooms', label: 'Gestion des salles', icon: 'edit_square' },
    { path: '/admin/bookings', label: 'Toutes les réservations', icon: 'list_alt' },
  ];

  constructor() {
    const notify = inject(NotifyService);
    inject(RealtimeService)
      .watch<{ message: string }>('/user/queue/notifications')
      .pipe(takeUntilDestroyed())
      .subscribe((notification) => {
        if (notification) {
          notify.info(notification.message);
        }
      });
  }
}
