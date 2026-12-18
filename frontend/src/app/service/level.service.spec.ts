import { TestBed } from '@angular/core/testing';

import { environment } from '../../environments/environment';
import { LevelService } from './level.service';

describe('LevelService', () => {
  let service: LevelService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(LevelService);
  });

  it('getLevelsRequest describe el GET /api/v1/levels sin parámetros', () => {
    const descriptor = service.getLevelsRequest();

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/levels`);
    // Sin método ni parámetros: el recurso asume GET y la petición la materializa
    // `httpResource()` en el componente, no el servicio.
    expect(descriptor.method).toBeUndefined();
    expect(descriptor.params).toBeUndefined();
  });
});
