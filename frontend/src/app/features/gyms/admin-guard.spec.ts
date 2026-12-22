import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';

import { CurrentUserService } from '@core/http/current-user.service';
import { adminGuard } from './admin-guard';

describe('adminGuard', () => {
  function runGuard(isAdmin: boolean) {
    TestBed.overrideProvider(CurrentUserService, {
      useValue: { loaded: Promise.resolve(), isAdmin: () => isAdmin },
    });
    return TestBed.runInInjectionContext(() => adminGuard({} as never, {} as never));
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: Router,
          useValue: {
            navigate: jasmine.createSpy('navigate').and.returnValue(Promise.resolve(true)),
          },
        },
      ],
    });
  });

  it('permite el acceso a un usuario con rol admin', async () => {
    await expectAsync(runGuard(true)).toBeResolvedTo(true);
    expect(TestBed.inject(Router).navigate as jasmine.Spy).not.toHaveBeenCalled();
  });

  it('redirige a la raíz a un usuario sin rol admin', async () => {
    await expectAsync(runGuard(false)).toBeResolvedTo(true);
    expect(TestBed.inject(Router).navigate as jasmine.Spy).toHaveBeenCalledWith(['/']);
  });
});
