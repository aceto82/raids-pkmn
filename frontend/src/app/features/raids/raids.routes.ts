import { Routes } from '@angular/router';

export const raidsRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./raids.component').then((m) => m.RaidsComponent),
  },
];
