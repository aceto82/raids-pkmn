import { Routes } from '@angular/router';

export const gymsRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./gyms.component').then((m) => m.GymsComponent),
  },
];
