import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { filter, switchMap } from 'rxjs';

import { ConfirmService } from '../../core/confirm.service';
import { EQUIPMENT_LABELS, Room } from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { RoomService } from '../../core/room.service';
import { RoomDialog } from './room-dialog';

@Component({
  selector: 'app-admin-rooms',
  imports: [MatButtonModule, MatIconModule, MatTableModule],
  template: `
    <main class="page">
      <h1>Gestion des salles</h1>
      <button matButton="filled" (click)="edit(null)">
        <mat-icon>add</mat-icon> Ajouter une salle
      </button>

      <div class="table-scroll">
        <table mat-table [dataSource]="list()">
          <ng-container matColumnDef="name">
            <th mat-header-cell *matHeaderCellDef>Nom</th>
            <td mat-cell *matCellDef="let room">{{ room.name }}</td>
          </ng-container>
          <ng-container matColumnDef="capacity">
            <th mat-header-cell *matHeaderCellDef>Capacité</th>
            <td mat-cell *matCellDef="let room">{{ room.capacity }}</td>
          </ng-container>
          <ng-container matColumnDef="floor">
            <th mat-header-cell *matHeaderCellDef>Étage</th>
            <td mat-cell *matCellDef="let room">{{ room.floor }}</td>
          </ng-container>
          <ng-container matColumnDef="equipment">
            <th mat-header-cell *matHeaderCellDef>Équipements</th>
            <td mat-cell *matCellDef="let room">{{ equipment(room) }}</td>
          </ng-container>
          <ng-container matColumnDef="active">
            <th mat-header-cell *matHeaderCellDef>État</th>
            <td mat-cell *matCellDef="let room">{{ room.active ? 'Active' : 'Désactivée' }}</td>
          </ng-container>
          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef>Actions</th>
            <td mat-cell *matCellDef="let room">
              <button matButton (click)="edit(room)">Modifier</button>
              @if (room.active) {
                <button matButton (click)="deactivate(room)">Désactiver</button>
              } @else {
                <button matButton (click)="activate(room)">Réactiver</button>
              }
            </td>
          </ng-container>
          <tr mat-header-row *matHeaderRowDef="columns"></tr>
          <tr mat-row *matRowDef="let room; columns: columns"></tr>
        </table>
      </div>
    </main>
  `,
})
export class AdminRooms {
  private readonly rooms = inject(RoomService);
  private readonly dialog = inject(MatDialog);
  private readonly confirm = inject(ConfirmService);
  private readonly notify = inject(NotifyService);

  protected readonly columns = ['name', 'capacity', 'floor', 'equipment', 'active', 'actions'];
  protected readonly list = signal<Room[]>([]);

  constructor() {
    this.load();
  }

  protected equipment(room: Room): string {
    return room.equipment.map((item) => EQUIPMENT_LABELS[item]).join(', ');
  }

  protected edit(room: Room | null): void {
    this.dialog
      .open(RoomDialog, { data: room, width: '460px', maxWidth: '95vw' })
      .afterClosed()
      .pipe(filter(Boolean))
      .subscribe(() => this.done('Salle enregistrée.'));
  }

  protected deactivate(room: Room): void {
    this.confirm
      .ask(`Désactiver la salle « ${room.name} » ? Elle ne pourra plus être réservée.`)
      .pipe(
        filter(Boolean),
        switchMap(() => this.rooms.deactivate(room.id)),
      )
      .subscribe({
        next: () => this.done('Salle désactivée.'),
        error: (error) => this.notify.error(error),
      });
  }

  protected activate(room: Room): void {
    this.rooms.save({ ...room, active: true }, room.id).subscribe({
      next: () => this.done('Salle réactivée.'),
      error: (error) => this.notify.error(error),
    });
  }

  private done(message: string): void {
    this.notify.info(message);
    this.load();
  }

  private load(): void {
    this.rooms.list().subscribe({
      next: (rooms) => this.list.set(rooms),
      error: (error) => this.notify.error(error),
    });
  }
}
