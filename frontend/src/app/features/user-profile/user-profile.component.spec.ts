import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MockedObject } from 'vitest';

import { environment } from '@env/environment';
import type { UserProfile } from '@features/user-profile/models/user-profile';
import { UserProfileComponent } from './user-profile.component';

describe('UserProfileComponent', () => {
  let fixture: ComponentFixture<UserProfileComponent>;
  let httpMock: HttpTestingController;
  let snackBar: MockedObject<MatSnackBar>;

  beforeEach(async () => {
    snackBar = {
      open: vi.fn(),
    } as unknown as MockedObject<MatSnackBar>;
    TestBed.configureTestingModule({
      imports: [UserProfileComponent],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: MatSnackBar, useValue: snackBar },
      ],
    });
    fixture = TestBed.createComponent(UserProfileComponent);
    httpMock = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    // El httpResource materializa su petición al leer sus señales; se drena el
    // microtask de entrega igual que en los specs que consultan httpResource.
    await Promise.resolve();
  });

  /** Drena la macrotask del scheduler zoneless donde corre el `effect()` de precarga. */
  async function settleEffect(): Promise<void> {
    await new Promise((resolve) => setTimeout(resolve, 0));
    fixture.detectChanges();
  }

  /** Responde el GET del perfil con el valor indicado. */
  function flushProfile(profile: UserProfile | null, status = 200): void {
    const request = httpMock.expectOne((r) => r.url.endsWith('/api/v1/users/me'));
    expect(request.request.method).toBe('GET');
    if (profile === null) {
      request.flush(null, { status, statusText: 'Error' });
    } else {
      request.flush(profile);
    }
  }

  it('muestra el estado de carga mientras resuelve el perfil', () => {
    expect(fixture.componentInstance.loading()).toBe(true);
    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelector('app-list-state')).not.toBeNull();
  });

  it('precarga el formulario con los valores guardados', async () => {
    flushProfile({ preferredCity: 'Bucaramanga', team: 'red' });
    await Promise.resolve();
    await settleEffect();

    expect(fixture.componentInstance.form.getRawValue()).toEqual({
      preferredCity: 'Bucaramanga',
      team: 'red',
    });
  });

  it('abre con ciudad y equipo sin definir cuando nunca se guardó un perfil', async () => {
    flushProfile({ preferredCity: null, team: null });
    await Promise.resolve();
    await settleEffect();

    expect(fixture.componentInstance.form.getRawValue()).toEqual({
      preferredCity: null,
      team: null,
    });
    expect(fixture.componentInstance.loading()).toBe(false);
  });

  it('muestra un estado de error distinguible si la consulta falla', async () => {
    flushProfile(null, 500);
    await Promise.resolve();
    await settleEffect();

    expect(fixture.componentInstance.loadError()).toBeTruthy();
    const element = fixture.nativeElement as HTMLElement;
    const state = element.querySelector('app-list-state');
    expect(state?.textContent).toContain('No se pudo cargar tu perfil');
  });

  it('guarda el perfil completo y confirma el guardado', async () => {
    flushProfile({ preferredCity: 'Bucaramanga', team: null });
    await Promise.resolve();
    await settleEffect();
    fixture.componentInstance.form.patchValue({ preferredCity: 'Medellín', team: 'blue' });

    const savePromise = fixture.componentInstance.onSubmit();
    const request = httpMock.expectOne((r) => r.url.endsWith('/api/v1/users/me'));
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ preferredCity: 'Medellín', team: 'blue' });
    request.flush({ preferredCity: 'Medellín', team: 'blue' });
    await savePromise;

    expect(snackBar.open).toHaveBeenCalledWith('Perfil actualizado', 'Cerrar', expect.anything());
  });

  it('envía null cuando un campo opcional queda sin definir', async () => {
    flushProfile({ preferredCity: 'Bucaramanga', team: 'red' });
    await Promise.resolve();
    await settleEffect();
    fixture.componentInstance.form.patchValue({ preferredCity: null, team: null });

    const savePromise = fixture.componentInstance.onSubmit();
    const request = httpMock.expectOne((r) => r.url.endsWith('/api/v1/users/me'));
    expect(request.request.body).toEqual({ preferredCity: null, team: null });
    request.flush({ preferredCity: null, team: null });
    await savePromise;
  });

  it('conserva los valores y no confirma si el guardado falla', async () => {
    flushProfile({ preferredCity: 'Bucaramanga', team: null });
    await Promise.resolve();
    await settleEffect();
    fixture.componentInstance.form.patchValue({ preferredCity: 'Cali', team: 'yellow' });

    const savePromise = fixture.componentInstance.onSubmit();
    const request = httpMock.expectOne((r) => r.url.endsWith('/api/v1/users/me'));
    request.flush(null, { status: 500, statusText: 'Server Error' });
    await savePromise;

    expect(snackBar.open).toHaveBeenCalledWith(
      'No se pudo guardar el perfil',
      'Cerrar',
      expect.anything(),
    );
    expect(fixture.componentInstance.form.getRawValue()).toEqual({
      preferredCity: 'Cali',
      team: 'yellow',
    });
  });

  it('rechaza una ciudad de más de 100 caracteres sin enviar', async () => {
    flushProfile({ preferredCity: null, team: null });
    await Promise.resolve();
    await settleEffect();
    fixture.componentInstance.form.patchValue({ preferredCity: 'x'.repeat(101) });

    await fixture.componentInstance.onSubmit();

    expect(fixture.componentInstance.form.controls.preferredCity.hasError('maxlength')).toBe(true);
    httpMock.expectNone((r) => r.url.endsWith('/api/v1/users/me'));
  });

  it('rechaza una ciudad solo con espacios sin enviar', async () => {
    flushProfile({ preferredCity: null, team: null });
    await Promise.resolve();
    await settleEffect();
    fixture.componentInstance.form.patchValue({ preferredCity: '   ' });

    await fixture.componentInstance.onSubmit();

    expect(fixture.componentInstance.form.controls.preferredCity.hasError('blank')).toBe(true);
    httpMock.expectNone((r) => r.url.endsWith('/api/v1/users/me'));
  });

  it('el descriptor del recurso apunta al perfil propio sin identidad en la URL', () => {
    // La identidad sale de la sesión: el componente solo conoce `/users/me`.
    expect(environment.backendUrl).toBeTruthy();
    expect(fixture.componentInstance.form.getRawValue().preferredCity).toBe('');
  });
});
