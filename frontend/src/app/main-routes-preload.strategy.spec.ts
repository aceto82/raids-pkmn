import { of, throwError } from 'rxjs';
import { firstValueFrom } from 'rxjs';

import type { Route } from '@angular/router';

import { MainRoutesPreloadStrategy } from './main-routes-preload.strategy';

describe('MainRoutesPreloadStrategy', () => {
  const strategy = new MainRoutesPreloadStrategy();

  it('precarga las rutas lazy sin guard', async () => {
    const route = { path: 'raids' } as Route;
    const fn = vi.fn(() => of('chunk'));

    const value = await firstValueFrom(strategy.preload(route, fn));

    expect(fn).toHaveBeenCalledTimes(1);
    expect(value).toBe('chunk');
  });

  it('omite las rutas protegidas con canActivate', async () => {
    const route = { path: 'admin', canActivate: [() => true] } as Route;
    const fn = vi.fn(() => of('chunk'));

    const value = await firstValueFrom(strategy.preload(route, fn));

    expect(fn).not.toHaveBeenCalled();
    expect(value).toBeNull();
  });

  it('omite las rutas protegidas con canMatch', async () => {
    const route = { path: 'formato', canMatch: [() => true] } as Route;
    const fn = vi.fn(() => of('chunk'));

    const value = await firstValueFrom(strategy.preload(route, fn));

    expect(fn).not.toHaveBeenCalled();
    expect(value).toBeNull();
  });

  it('traga los errores de precarga y completa con null', async () => {
    const route = { path: 'raids' } as Route;
    const fn = vi.fn(() => throwError(() => new Error('chunk caído')));

    const value = await firstValueFrom(strategy.preload(route, fn));

    expect(fn).toHaveBeenCalledTimes(1);
    expect(value).toBeNull();
  });
});
