import { Routes } from '@angular/router';

/**
 * Rutas de la feature de perfil del usuario autenticado
 * (change user-profile-frontend-and-header-nav): pantalla `/perfil` para
 * consultar y actualizar la ciudad de preferencia y el equipo de la cuenta.
 */
export const userProfileRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./user-profile.component').then((m) => m.UserProfileComponent),
  },
];
