import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';

import { EQUIPMENT, EQUIPMENT_LABELS, Room } from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { RoomService } from '../../core/room.service';

@Component({
  selector: 'app-room-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatCheckboxModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
  ],
  template: `
    <h2 mat-dialog-title>{{ room ? 'Modifier la salle' : 'Nouvelle salle' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content class="form-column">
        <mat-form-field>
          <mat-label>Nom</mat-label>
          <input matInput formControlName="name" maxlength="100" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>Description</mat-label>
          <textarea matInput formControlName="description" maxlength="500" rows="2"></textarea>
        </mat-form-field>
        <mat-form-field>
          <mat-label>Capacité</mat-label>
          <input matInput type="number" min="1" max="1000" formControlName="capacity" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>Étage</mat-label>
          <input matInput type="number" min="-10" max="200" formControlName="floor" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>Équipements</mat-label>
          <mat-select formControlName="equipment" multiple>
            @for (item of equipmentList; track item) {
              <mat-option [value]="item">{{ labels[item] }}</mat-option>
            }
          </mat-select>
        </mat-form-field>
        <mat-checkbox formControlName="active">Salle active</mat-checkbox>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Annuler</button>
        <button matButton="filled" type="submit" [disabled]="form.invalid || pending()">
          Enregistrer
        </button>
      </mat-dialog-actions>
    </form>
  `,
})
export class RoomDialog {
  protected readonly room = inject<Room | null>(MAT_DIALOG_DATA);
  private readonly ref = inject<MatDialogRef<RoomDialog>>(MatDialogRef);
  private readonly rooms = inject(RoomService);
  private readonly notify = inject(NotifyService);

  protected readonly equipmentList = EQUIPMENT;
  protected readonly labels = EQUIPMENT_LABELS;
  protected readonly pending = signal(false);
  protected readonly form = inject(FormBuilder).nonNullable.group({
    name: [this.room?.name ?? '', [Validators.required, Validators.pattern(/.*\S.*/)]],
    description: [this.room?.description ?? ''],
    capacity: [
      this.room?.capacity ?? 4,
      [Validators.required, Validators.min(1), Validators.max(1000)],
    ],
    floor: [this.room?.floor ?? 0, [Validators.required, Validators.min(-10), Validators.max(200)]],
    equipment: [this.room?.equipment ?? []],
    active: [this.room?.active ?? true],
  });

  protected submit(): void {
    if (this.form.invalid) {
      return;
    }
    this.pending.set(true);
    this.rooms.save(this.form.getRawValue(), this.room?.id).subscribe({
      next: () => this.ref.close(true),
      error: (error) => {
        this.pending.set(false);
        this.notify.error(error);
      },
    });
  }
}
