import { Routes } from '@angular/router';

import { adminGuard } from './admin-guard';

export const gymsRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./gyms.component').then((m) => m.GymsComponent),
  },
  {
    path: 'nuevo',
    loadComponent: () => import('./gym-form/gym-form.component').then((m) => m.GymFormComponent),
  },
  {
    path: 'mios',
    loadComponent: () => import('./my-gyms/my-gyms.component').then((m) => m.MyGymsComponent),
  },
  {
    path: 'admin',
    canActivate: [adminGuard],
    loadComponent: () =>
      import('./admin-gyms/admin-gyms.component').then((m) => m.AdminGymsComponent),
  },
];
