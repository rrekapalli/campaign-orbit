import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { SessionService } from './core/session';

const auth: CanActivateFn = async () => {
  const session = inject(SessionService);
  const router = inject(Router);
  if (!session.signedIn()) return router.createUrlTree(['/login']);
  return (await session.ensureUser()) ? true : router.createUrlTree(['/login']);
};

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./pages/login').then((m) => m.LoginComponent) },
  { path: 'auth/callback', loadComponent: () => import('./pages/callback').then((m) => m.CallbackComponent) },
  {
    path: '',
    canActivate: [auth],
    loadComponent: () => import('./pages/shell').then((m) => m.ShellComponent),
    children: [
      { path: '', loadComponent: () => import('./pages/home').then((m) => m.HomeComponent) },
      { path: 'campaigns', loadComponent: () => import('./pages/campaigns').then((m) => m.CampaignsComponent) },
      { path: 'campaigns/:id', loadComponent: () => import('./pages/campaign-detail').then((m) => m.CampaignDetailComponent) },
      { path: 'leads', loadComponent: () => import('./pages/leads').then((m) => m.LeadsComponent) },
      { path: 'notifications', loadComponent: () => import('./pages/notes').then((m) => m.NotesComponent) },
      { path: 'settings', loadComponent: () => import('./pages/settings').then((m) => m.SettingsComponent) },
    ],
  },
];
