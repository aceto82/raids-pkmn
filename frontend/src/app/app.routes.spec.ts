import { TestBed } from '@angular/core/testing';
import { provideRouter, Router, RouterStateSnapshot } from '@angular/router';

import { routes } from './app.routes';

describe('app.routes', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      providers: [provideRouter(routes)],
    }).compileComponents();
  });

  it('redirige una URL desconocida a la página de inicio', async () => {
    const router = TestBed.inject(Router);
    await router.navigate(['/ruta-inexistente']);
    expect(router.url).toBe('/');
  });

  it('mantiene la ruta raíz en el listado de gimnasios', async () => {
    const router = TestBed.inject(Router);
    await router.navigate(['/']);
    expect(router.url).toBe('/');
  });

  it('carga la pantalla de perfil en /perfil', async () => {
    const router = TestBed.inject(Router);
    await router.navigate(['/perfil']);
    expect(router.url).toBe('/perfil');
    const snapshot = router.routerState.snapshot as RouterStateSnapshot;
    const matched = snapshot.root.children[0];
    expect(matched.routeConfig?.path).toBe('perfil');
  });
});
