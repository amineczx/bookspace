import { Injectable, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

import { errorMessage } from './errors';

@Injectable({ providedIn: 'root' })
export class NotifyService {
  private readonly snackBar = inject(MatSnackBar);

  info(message: string): void {
    this.snackBar.open(message, 'OK', { duration: 5000 });
  }

  error(error: unknown): void {
    this.snackBar.open(errorMessage(error), 'Fermer', { duration: 7000 });
  }
}
