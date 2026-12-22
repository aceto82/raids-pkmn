import { Routes } from '@angular/router';

import { gymSelectedGuard } from './gym-selected.guard';

export const raidFormRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./raid-form.component').then((m) => m.RaidFormComponent),
    canActivate: [gymSelectedGuard],
  },
];
