import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { catchError, filter, of, switchMap } from 'rxjs';

import { BookingFilter, BookingService } from '../../core/booking.service';
import { ConfirmService } from '../../core/confirm.service';
import { Booking, STATUS_LABELS } from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { RealtimeService } from '../../core/realtime.service';
import { RoomService } from '../../core/room.service';

@Component({
  selector: 'app-admin-bookings',
  imports: [
    DatePipe,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatTableModule,
  ],
  template: `
    <main class="page">
      <h1>Toutes les réservations</h1>

      <div class="filters">
        <mat-form-field>
          <mat-label>Salle</mat-label>
          <mat-select
            [value]="filter().roomId ?? null"
            (selectionChange)="update({ roomId: $event.value })"
          >
            <mat-option [value]="null">Toutes</mat-option>
            @for (room of rooms(); track room.id) {
              <mat-option [value]="room.id">{{ room.name }}</mat-option>
            }
          </mat-select>
        </mat-form-field>
        <mat-form-field>
          <mat-label>Date</mat-label>
          <input matInput type="date" #date (change)="update({ date: date.value })" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>Statut</mat-label>
          <mat-select
            [value]="filter().status ?? ''"
            (selectionChange)="update({ status: $event.value })"
          >
            <mat-option value="">Tous</mat-option>
            <mat-option value="CONFIRMED">{{ statusLabels.CONFIRMED }}</mat-option>
            <mat-option value="CANCELLED">{{ statusLabels.CANCELLED }}</mat-option>
          </mat-select>
        </mat-form-field>
      </div>

      <p class="muted">{{ list().length }} réservation(s)</p>
      <div class="table-scroll">
        <table mat-table [dataSource]="list()">
          <ng-container matColumnDef="start">
            <th mat-header-cell *matHeaderCellDef>Quand</th>
            <td mat-cell *matCellDef="let b">
              {{ b.start | date: 'dd/MM/yy HH:mm' }} - {{ b.end | date: 'HH:mm' }}
            </td>
          </ng-container>
          <ng-container matColumnDef="room">
            <th mat-header-cell *matHeaderCellDef>Salle</th>
            <td mat-cell *matCellDef="let b">{{ b.roomName }}</td>
          </ng-container>
          <ng-container matColumnDef="title">
            <th mat-header-cell *matHeaderCellDef>Titre</th>
            <td mat-cell *matCellDef="let b">{{ b.title }}</td>
          </ng-container>
          <ng-container matColumnDef="user">
            <th mat-header-cell *matHeaderCellDef>Par</th>
            <td mat-cell *matCellDef="let b">{{ b.userName }}</td>
          </ng-container>
          <ng-container matColumnDef="status">
            <th mat-header-cell *matHeaderCellDef>Statut</th>
            <td mat-cell *matCellDef="let b">{{ label(b) }}</td>
          </ng-container>
          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef></th>
            <td mat-cell *matCellDef="let b">
              @if (b.status !== 'CANCELLED') {
                <button matButton (click)="cancel(b)">Annuler</button>
              }
            </td>
          </ng-container>
          <tr mat-header-row *matHeaderRowDef="columns"></tr>
          <tr mat-row *matRowDef="let b; columns: columns"></tr>
        </table>
      </div>
    </main>
  `,
})
export class AdminBookings {
  private readonly bookings = inject(BookingService);
  private readonly confirm = inject(ConfirmService);
  private readonly notify = inject(NotifyService);

  protected readonly columns = ['start', 'room', 'title', 'user', 'status', 'actions'];
  protected readonly statusLabels = STATUS_LABELS;
  protected readonly filter = signal<BookingFilter>({});
  protected readonly list = signal<Booking[]>([]);
  protected readonly rooms = toSignal(
    inject(RoomService)
      .list()
      .pipe(catchError(() => of([]))),
    { initialValue: [] },
  );

  constructor() {
    const realtime = inject(RealtimeService);
    toObservable(this.filter)
      .pipe(
        switchMap((value) => realtime.live('/topic/bookings', () => this.bookings.search(value))),
        takeUntilDestroyed(),
      )
      .subscribe((list) => this.list.set(list));
  }

  protected update(change: BookingFilter): void {
    this.filter.update((value) => ({ ...value, ...change }));
  }

  protected label(booking: Booking): string {
    return STATUS_LABELS[booking.status];
  }

  protected cancel(booking: Booking): void {
    this.confirm
      .ask(`Annuler « ${booking.title} » de ${booking.userName} ?`)
      .pipe(
        filter(Boolean),
        switchMap(() => this.bookings.cancel(booking.id)),
      )
      .subscribe({
        next: () => {
          this.notify.info('Réservation annulée.');
          this.update({});
        },
        error: (error) => this.notify.error(error),
      });
  }
}
