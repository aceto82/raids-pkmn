import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadChildren: () => import('./features/gyms/gyms.routes').then((m) => m.gymsRoutes),
  },
  {
    path: 'formato',
    loadChildren: () =>
      import('./features/raid-form/raid-form.routes').then((m) => m.raidFormRoutes),
  },
  {
    path: 'raids',
    loadChildren: () => import('./features/raids/raids.routes').then((m) => m.raidsRoutes),
  },
  {
    path: 'perfil',
    loadChildren: () =>
      import('./features/user-profile/user-profile.routes').then((m) => m.userProfileRoutes),
  },
  { path: '**', redirectTo: '' },
];
