import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { Subject, filter, merge, switchMap } from 'rxjs';

import { AuthService } from '../../auth/auth.service';
import { BookingService, canCancel } from '../../core/booking.service';
import { ConfirmService } from '../../core/confirm.service';
import { Booking, STATUS_LABELS } from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { RealtimeService } from '../../core/realtime.service';
import { roomNow } from '../../core/time';

@Component({
  selector: 'app-my-bookings',
  imports: [DatePipe, MatButtonModule, MatCardModule],
  templateUrl: './my-bookings.html',
  styleUrl: './my-bookings.scss',
})
export class MyBookings {
  private readonly bookings = inject(BookingService);
  private readonly confirm = inject(ConfirmService);
  private readonly notify = inject(NotifyService);
  private readonly auth = inject(AuthService);
  private readonly refresh = new Subject<void>();

  protected readonly statusLabels = STATUS_LABELS;
  private readonly all = signal<Booking[] | null>(null);

  protected readonly groups = computed(() => {
    const list = this.all();
    if (!list) {
      return null;
    }
    const now = roomNow();
    return [
      {
        title: 'À venir',
        empty: 'Aucune réservation à venir.',
        list: list.filter((b) => b.end > now),
      },
      {
        title: 'Passées',
        empty: 'Aucune réservation passée.',
        list: list.filter((b) => b.end <= now).reverse(),
      },
    ];
  });

  constructor() {
    const realtime = inject(RealtimeService);
    merge(
      realtime.live('/topic/bookings', () => this.bookings.mine()),
      this.refresh.pipe(switchMap(() => this.bookings.mine())),
    )
      .pipe(takeUntilDestroyed())
      .subscribe((list) => this.all.set(list));
  }

  protected cancellable(booking: Booking): boolean {
    return booking.end > roomNow() && canCancel(booking, this.auth.isStaff());
  }

  protected cancel(booking: Booking): void {
    this.confirm
      .ask(`Annuler « ${booking.title} » (${booking.roomName}) ?`)
      .pipe(
        filter(Boolean),
        switchMap(() => this.bookings.cancel(booking.id)),
      )
      .subscribe({
        next: () => {
          this.notify.info('Réservation annulée.');
          this.refresh.next();
        },
        error: (error) => {
          this.notify.error(error);
          this.refresh.next();
        },
      });
  }
}
