import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { AcademicsPage } from './features/academics/academics-page';
import { AuthPage } from './features/auth/auth-page';
import { DashboardPage } from './features/dashboard/dashboard-page';
import { ProductivityPage } from './features/productivity/productivity-page';

export const routes: Routes = [
  { path: 'login', component: AuthPage },
  { path: 'dashboard', component: DashboardPage, canActivate: [authGuard] },
  { path: 'academics', component: AcademicsPage, canActivate: [authGuard] },
  {
    path: 'assessments',
    loadComponent: () => import('./features/assessments/assessments-page').then((page) => page.AssessmentsPage),
    canActivate: [authGuard],
  },
  { path: 'timetable', component: ProductivityPage, canActivate: [authGuard] },
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: '**', redirectTo: 'dashboard' },
];
