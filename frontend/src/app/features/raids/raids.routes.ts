import { Routes } from '@angular/router';

export const raidsRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./raids.component').then((m) => m.RaidsComponent),
  },
  {
    // Detalle público por id (change add-public-raid-share-view): sin guard y sin
    // entrada en el navbar; se alcanza desde la URL compartible del backend.
    path: ':id',
    loadComponent: () =>
      import('./public-raid-detail/public-raid-detail.component').then(
        (m) => m.PublicRaidDetailComponent,
      ),
  },
];
