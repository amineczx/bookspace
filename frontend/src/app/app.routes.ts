import { Routes } from '@angular/router';

import { authGuard } from './auth/auth.guard';
import { Home } from './pages/home/home';
import { Login } from './pages/login/login';
import { Register } from './pages/register/register';

export const routes: Routes = [
  { path: '', component: Home, canActivate: [authGuard], title: 'BookSpace' },
  { path: 'login', component: Login, title: 'Connexion - BookSpace' },
  { path: 'register', component: Register, title: 'Inscription - BookSpace' },
  { path: '**', redirectTo: '' },
];
