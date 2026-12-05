import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { SessionService } from '../../../../src/app/core/session';

const auth: CanActivateFn = async () => {
  const session = inject(SessionService);
  const router = inject(Router);
  if (!session.signedIn()) return router.createUrlTree(['/login']);
  return (await session.ensureUser()) ? true : router.createUrlTree(['/login']);
};

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('../../../../src/app/pages/login').then((m) => m.LoginComponent) },
  { path: 'auth/callback', loadComponent: () => import('../../../../src/app/pages/callback').then((m) => m.CallbackComponent) },
  {
    path: '',
    canActivate: [auth],
    loadComponent: () => import('./shell').then((m) => m.MobileShellComponent),
    children: [
      { path: '', loadComponent: () => import('./today').then((m) => m.TodayComponent) },
      { path: 'share', loadComponent: () => import('./share').then((m) => m.ShareComponent) },
      { path: 'lead', loadComponent: () => import('./capture').then((m) => m.CaptureComponent) },
      { path: 'results', loadComponent: () => import('./results').then((m) => m.ResultsComponent) },
    ],
  },
];
