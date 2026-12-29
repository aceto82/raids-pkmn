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

  /**
   * La ruta pública de una raid (change add-public-raid-share-view): no lleva
   * guard, así que un visitante sin sesión la alcanza directamente.
   */
  it('carga el detalle público de una raid en /raids/:id sin guard', async () => {
    const router = TestBed.inject(Router);
    await router.navigate(['/raids/raid-1']);
    expect(router.url).toBe('/raids/raid-1');

    const snapshot = router.routerState.snapshot as RouterStateSnapshot;
    const raids = snapshot.root.children.find((child) => child.routeConfig?.path === 'raids');
    const detail = raids?.children.find((child) => child.routeConfig?.path === ':id');
    expect(detail?.routeConfig?.canMatch ?? []).toEqual([]);
    expect(detail?.routeConfig?.canActivate ?? []).toEqual([]);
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
