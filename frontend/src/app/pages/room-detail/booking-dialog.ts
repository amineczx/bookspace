import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';

import { BookingService } from '../../core/booking.service';
import { Room, Slot } from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { minutesOf, timeOf } from '../../core/time';

export interface BookingDialogData {
  room: Room;
  date: string;
  start: string;
  slots: Slot[];
}

/** Durations allowed from a start time: 30 minutes to 4 hours, over free slots only. */
export function freeDurations(slots: Slot[], start: string): number[] {
  const first = slots.findIndex((slot) => slot.start === start);
  const durations: number[] = [];
  for (
    let i = first;
    i >= 0 && i < slots.length && slots[i].available && durations.length < 8;
    i++
  ) {
    durations.push((durations.length + 1) * 30);
  }
  return durations;
}

@Component({
  selector: 'app-booking-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
  ],
  template: `
    <h2 mat-dialog-title>Réserver {{ data.room.name }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content class="form-column">
        <p>Le {{ data.date.split('-').reverse().join('/') }} à {{ data.start.slice(0, 5) }}</p>
        <mat-form-field>
          <mat-label>Titre</mat-label>
          <input matInput formControlName="title" maxlength="150" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>Durée</mat-label>
          <mat-select formControlName="duration">
            @for (minutes of durations; track minutes) {
              <mat-option [value]="minutes">{{ label(minutes) }}</mat-option>
            }
          </mat-select>
        </mat-form-field>
        <mat-form-field>
          <mat-label>Participants</mat-label>
          <input
            matInput
            type="number"
            min="1"
            [max]="data.room.capacity"
            formControlName="participants"
          />
          <mat-hint>{{ data.room.capacity }} au maximum</mat-hint>
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Annuler</button>
        <button matButton="filled" type="submit" [disabled]="form.invalid || pending()">
          Réserver
        </button>
      </mat-dialog-actions>
    </form>
  `,
})
export class BookingDialog {
  protected readonly data = inject<BookingDialogData>(MAT_DIALOG_DATA);
  private readonly ref = inject<MatDialogRef<BookingDialog>>(MatDialogRef);
  private readonly bookings = inject(BookingService);
  private readonly notify = inject(NotifyService);

  protected readonly durations = freeDurations(this.data.slots, this.data.start);
  protected readonly pending = signal(false);
  protected readonly form = inject(FormBuilder).nonNullable.group({
    title: ['', [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(150)]],
    duration: [this.durations[1] ?? 30, Validators.required],
    participants: [
      1,
      [Validators.required, Validators.min(1), Validators.max(this.data.room.capacity)],
    ],
  });

  protected label(minutes: number): string {
    const hours = Math.floor(minutes / 60);
    const rest = minutes % 60;
    return hours ? `${hours} h${rest ? ' ' + rest : ''}` : `${rest} min`;
  }

  protected submit(): void {
    if (this.form.invalid) {
      return;
    }
    const { title, duration, participants } = this.form.getRawValue();
    const { room, date, start } = this.data;
    this.pending.set(true);
    this.bookings
      .create({
        roomId: room.id,
        title,
        participants,
        start: `${date}T${start.slice(0, 5)}:00`,
        end: `${date}T${timeOf(minutesOf(start) + duration)}:00`,
      })
      .subscribe({
        next: () => {
          this.notify.info('Réservation enregistrée.');
          this.ref.close(true);
        },
        error: (error) => {
          this.pending.set(false);
          this.notify.error(error);
        },
      });
  }
}
