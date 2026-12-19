import { AuthNavigationService } from './auth-navigation.service';
import { environment } from '../../environments/environment';

describe('AuthNavigationService', () => {
  const service = new AuthNavigationService();

  it('getLoginUrl devuelve la URL de login con el returnUrl del frontend', () => {
    expect(service.getLoginUrl()).toBe(
      `${environment.backendUrl}/oauth2/authorization/keycloak?returnUrl=${encodeURIComponent(environment.frontendUrl)}`,
    );
  });
});
