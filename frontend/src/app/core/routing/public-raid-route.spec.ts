import { isPublicRaidPath } from './public-raid-route';

describe('isPublicRaidPath', () => {
  it('reconoce el detalle público con id', () => {
    expect(isPublicRaidPath('/raids/123e4567-e89b-12d3-a456-426614174000')).toBeTruthy();
    expect(isPublicRaidPath('/raids/abc-123')).toBeTruthy();
  });

  it('reconoce el detalle público con query o fragmento', () => {
    expect(isPublicRaidPath('/raids/abc-123?foo=bar')).toBeTruthy();
    expect(isPublicRaidPath('/raids/abc-123#seccion')).toBeTruthy();
  });

  it('no reconoce el listado de raids ni otras rutas', () => {
    expect(isPublicRaidPath('/raids')).toBeFalsy();
    expect(isPublicRaidPath('/raids/')).toBeFalsy();
    expect(isPublicRaidPath('/')).toBeFalsy();
    expect(isPublicRaidPath('/formato')).toBeFalsy();
    expect(isPublicRaidPath('/gyms')).toBeFalsy();
  });
});
