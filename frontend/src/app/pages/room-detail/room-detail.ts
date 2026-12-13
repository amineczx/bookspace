import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { RouterLink } from '@angular/router';
import { combineLatest, switchMap, tap } from 'rxjs';

import { EQUIPMENT_LABELS, Room, Slot } from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { RealtimeService } from '../../core/realtime.service';
import { RoomService } from '../../core/room.service';
import { addDays, roomNow, today } from '../../core/time';
import { BookingDialog, BookingDialogData } from './booking-dialog';

@Component({
  selector: 'app-room-detail',
  imports: [RouterLink, MatButtonModule, MatFormFieldModule, MatIconModule, MatInputModule],
  templateUrl: './room-detail.html',
  styleUrl: './room-detail.scss',
})
export class RoomDetail {
  /** Bound from the route. */
  readonly id = input.required<string>();
  /** Optional query parameter, to open a given day. */
  readonly date = input<string>();

  private readonly dialog = inject(MatDialog);

  protected readonly labels = EQUIPMENT_LABELS;
  protected readonly day = linkedSignal(() => this.date() || today());
  protected readonly room = signal<Room | null>(null);
  private readonly slots = signal<Slot[]>([]);

  protected readonly planning = computed(() => {
    const now = roomNow();
    const active = this.room()?.active ?? false;
    return this.slots().map((slot) => {
      const past = `${this.day()}T${slot.start}` < now;
      const state = !active ? 'closed' : !slot.available ? 'busy' : past ? 'past' : 'free';
      return { ...slot, state };
    });
  });

  constructor() {
    const rooms = inject(RoomService);
    const realtime = inject(RealtimeService);
    const notify = inject(NotifyService);

    toObservable(this.id)
      .pipe(
        switchMap((id) => rooms.get(Number(id))),
        takeUntilDestroyed(),
      )
      .subscribe({ next: (room) => this.room.set(room), error: (error) => notify.error(error) });

    combineLatest([toObservable(this.id), toObservable(this.day)])
      .pipe(
        tap(() => this.slots.set([])),
        switchMap(([id, day]) =>
          realtime.live(`/topic/rooms/${id}`, () => rooms.availability(Number(id), day)),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((availability) => this.slots.set(availability.slots));
  }

  protected shift(days: number): void {
    this.day.set(addDays(this.day(), days));
  }

  protected pick(value: string): void {
    if (value) {
      this.day.set(value);
    }
  }

  protected book(slot: Slot): void {
    const data: BookingDialogData = {
      room: this.room()!,
      date: this.day(),
      start: slot.start,
      slots: this.slots(),
    };
    this.dialog.open(BookingDialog, { data, width: '420px', maxWidth: '95vw' });
  }
}
