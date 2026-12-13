import { Component, Injectable, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialog, MatDialogModule } from '@angular/material/dialog';
import { Observable, map } from 'rxjs';

@Component({
  selector: 'app-confirm-dialog',
  imports: [MatButtonModule, MatDialogModule],
  template: `
    <h2 mat-dialog-title>Confirmation</h2>
    <mat-dialog-content>{{ message }}</mat-dialog-content>
    <mat-dialog-actions align="end">
      <button matButton mat-dialog-close>Retour</button>
      <button matButton="filled" [mat-dialog-close]="true">Confirmer</button>
    </mat-dialog-actions>
  `,
})
export class ConfirmDialog {
  protected readonly message = inject<string>(MAT_DIALOG_DATA);
}

@Injectable({ providedIn: 'root' })
export class ConfirmService {
  private readonly dialog = inject(MatDialog);

  ask(message: string): Observable<boolean> {
    return this.dialog
      .open(ConfirmDialog, { data: message })
      .afterClosed()
      .pipe(map((answer) => answer === true));
  }
}
