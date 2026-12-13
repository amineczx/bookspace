import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';

import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const loginPage = inject(Router).parseUrl('/login');

  if (!auth.token) {
    return loginPage;
  }
  if (auth.user()) {
    return true;
  }
  // After a page reload only the token is left: fetch the user again.
  return auth.loadUser().pipe(
    map(() => true),
    catchError(() => of(loginPage)),
  );
};
