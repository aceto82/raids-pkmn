import { Routes } from '@angular/router';

import { gymSelectedGuard } from './gym-selected.guard';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./component/gyms/gyms.component').then((m) => m.GymsComponent),
  },
  {
    path: 'formato',
    loadComponent: () => import('./component/gym/gym.component').then((m) => m.GymComponent),
    canActivate: [gymSelectedGuard],
  },
  {
    path: 'raids',
    loadComponent: () => import('./component/raids/raids.component').then((m) => m.RaidsComponent),
  },
  { path: '**', redirectTo: '' },
];
