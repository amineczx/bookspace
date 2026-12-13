import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';

import { EQUIPMENT, EQUIPMENT_LABELS, Equipment, Room } from '../../core/models';
import { RealtimeService } from '../../core/realtime.service';
import { RoomFilter, RoomService } from '../../core/room.service';
import { today } from '../../core/time';

@Component({
  selector: 'app-rooms',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './rooms.html',
  styleUrl: './rooms.scss',
})
export class Rooms {
  protected readonly equipmentList = EQUIPMENT;
  protected readonly labels = EQUIPMENT_LABELS;
  protected readonly rooms = signal<Room[] | null>(null);
  protected readonly filter = signal<RoomFilter>({});

  protected readonly form = inject(FormBuilder).group({
    minCapacity: [null as number | null],
    equipment: [[] as Equipment[]],
    date: [''],
    from: [''],
    to: [''],
  });

  constructor() {
    const service = inject(RoomService);
    const realtime = inject(RealtimeService);
    toObservable(this.filter)
      .pipe(
        // A booking changes which rooms are free on the chosen period.
        switchMap((filter) => realtime.live('/topic/bookings', () => service.list(filter))),
        takeUntilDestroyed(),
      )
      .subscribe((rooms) => this.rooms.set(rooms));
  }

  protected search(): void {
    const { minCapacity, equipment, date, from, to } = this.form.getRawValue();
    const day = date || today();
    this.filter.set({
      minCapacity,
      equipment: equipment ?? [],
      ...(from && to ? { from: `${day}T${from}:00`, to: `${day}T${to}:00` } : {}),
    });
  }

  protected reset(): void {
    this.form.reset({ equipment: [], date: '', from: '', to: '' });
    this.filter.set({});
  }
}
