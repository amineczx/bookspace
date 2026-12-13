import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { catchError, of, switchMap } from 'rxjs';

import { BookingService } from '../../core/booking.service';
import { CalendarEntry } from '../../core/models';
import { RealtimeService } from '../../core/realtime.service';
import { RoomService } from '../../core/room.service';
import { addDays, mondayOf, today } from '../../core/time';
import { layoutDay } from './layout';

@Component({
  selector: 'app-calendar',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatSelectModule,
  ],
  templateUrl: './calendar.html',
  styleUrl: './calendar.scss',
})
export class Calendar {
  protected readonly hours = Array.from({ length: 12 }, (_, i) => `${8 + i}:00`);
  protected readonly today = today();
  protected readonly monday = signal(mondayOf(this.today));
  protected readonly roomId = signal<number | null>(null);
  protected readonly rooms = toSignal(
    inject(RoomService)
      .list()
      .pipe(catchError(() => of([]))),
    { initialValue: [] },
  );
  private readonly entries = signal<CalendarEntry[]>([]);

  protected readonly days = computed(() => {
    const roomId = this.roomId();
    const entries = this.entries().filter((entry) => !roomId || entry.roomId === roomId);
    return Array.from({ length: 7 }, (_, i) => {
      const date = addDays(this.monday(), i);
      return { date, blocks: layoutDay(entries.filter((e) => e.start.startsWith(date))) };
    });
  });

  constructor() {
    const bookings = inject(BookingService);
    const realtime = inject(RealtimeService);
    toObservable(this.monday)
      .pipe(
        switchMap((monday) =>
          realtime.live('/topic/bookings', () => bookings.calendar(monday, addDays(monday, 6))),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((entries) => this.entries.set(entries));
  }

  protected shift(weeks: number): void {
    this.monday.set(addDays(this.monday(), 7 * weeks));
  }

  protected current(): void {
    this.monday.set(mondayOf(this.today));
  }
}
