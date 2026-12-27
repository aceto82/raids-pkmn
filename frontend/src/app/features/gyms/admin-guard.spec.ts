import { Mock } from 'vitest';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';

import { CurrentUserService } from '@core/http/current-user.service';
import { adminGuard } from './admin-guard';

describe('adminGuard', () => {
  function runGuard(isAdmin: boolean) {
    TestBed.overrideProvider(CurrentUserService, {
      useValue: { ready: signal(true), isAdmin: () => isAdmin },
    });
    return TestBed.runInInjectionContext(() => adminGuard({} as never, {} as never));
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: Router,
          useValue: {
            navigate: vi.fn().mockReturnValue(Promise.resolve(true)),
          },
        },
      ],
    });
  });

  it('permite el acceso a un usuario con rol admin', async () => {
    await expect(runGuard(true)).resolves.toEqual(true);
    expect(TestBed.inject(Router).navigate as Mock).not.toHaveBeenCalled();
  });

  it('redirige a la raíz a un usuario sin rol admin', async () => {
    await expect(runGuard(false)).resolves.toEqual(true);
    expect(TestBed.inject(Router).navigate as Mock).toHaveBeenCalledWith(['/']);
  });
});
