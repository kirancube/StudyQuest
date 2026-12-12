import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { AuthPage } from './features/auth/auth-page';
import { DashboardPage } from './features/dashboard/dashboard-page';

export const routes: Routes = [
  { path: 'login', component: AuthPage },
  { path: 'dashboard', component: DashboardPage, canActivate: [authGuard] },
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: '**', redirectTo: 'dashboard' },
];
