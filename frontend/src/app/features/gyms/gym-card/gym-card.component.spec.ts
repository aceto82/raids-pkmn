import { Mock } from 'vitest';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatSnackBar } from '@angular/material/snack-bar';
import { TestBed } from '@angular/core/testing';

import type { Gym } from '@features/gyms/models/gym';
import { GymCardComponent } from './gym-card.component';

describe('GymCardComponent', () => {
  let clipboardCopy: Mock;
  let snackBarOpen: Mock;

  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Springfield',
    coordinates: { latitude: 1.5, longitude: -2.25 },
    status: 'ACTIVO',
  };

  beforeEach(() => {
    clipboardCopy = vi.fn().mockReturnValue(true);
    snackBarOpen = vi.fn();
    TestBed.configureTestingModule({
      imports: [GymCardComponent],
      providers: [
        { provide: Clipboard, useValue: { copy: clipboardCopy } },
        { provide: MatSnackBar, useValue: { open: snackBarOpen } },
        provideNoopAnimations(),
      ],
    });
  });

  function createComponent(gymToRender: Gym = gym) {
    const fixture = TestBed.createComponent(GymCardComponent);
    fixture.componentRef.setInput('gym', gymToRender);
    fixture.detectChanges();
    return fixture;
  }

  it('renderiza nombre, dirección, ciudad y coordenadas', () => {
    const fixture = createComponent();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('.gym-title')?.textContent?.trim()).toBe('Gimnasio Norte');
    expect(element.querySelector('.gym-desc')?.textContent?.trim()).toBe('Av. Siempreviva 742');
    expect(element.textContent).toContain('Springfield');
    expect(element.textContent).toContain('1.5, -2.25');
  });

  it('el clic en el cuerpo de la tarjeta no emite `selected` (la tarjeta no es interactiva)', () => {
    const fixture = createComponent();
    const emitted: Gym[] = [];
    fixture.componentInstance.selected.subscribe((value) => emitted.push(value));
    (fixture.nativeElement.querySelector('.gym-card') as HTMLElement).click();
    expect(emitted.length).toBe(0);
  });

  it('el botón "Seleccionar" emite `selected` una sola vez con el gimnasio', () => {
    const fixture = createComponent();
    const emitted: Gym[] = [];
    fixture.componentInstance.selected.subscribe((value) => emitted.push(value));
    (fixture.nativeElement.querySelector('.gym-select') as HTMLElement).click();
    expect(emitted.length).toBe(1);
    expect(emitted[0].id).toBe('gym-1');
  });

  it('el botón de coordenadas copia "lat, lng" y muestra snackbar sin seleccionar', () => {
    const fixture = createComponent();
    const emitted: Gym[] = [];
    fixture.componentInstance.selected.subscribe((value) => emitted.push(value));
    const button = fixture.nativeElement.querySelector('.meta-copy') as HTMLElement;
    // El nombre accesible incluye las coordenadas visibles (regla axe
    // label-content-name-mismatch, change frontend-review-followups).
    expect(button.getAttribute('aria-label')).toBe('Copiar coordenadas 1.5, -2.25');
    button.click();
    expect(clipboardCopy).toHaveBeenCalledTimes(1);
    expect(clipboardCopy).toHaveBeenCalledWith('1.5, -2.25');
    expect(snackBarOpen).toHaveBeenCalledTimes(1);
    expect(snackBarOpen).toHaveBeenCalledWith('Coordenadas copiadas al portapapeles');
    expect(emitted.length).toBe(0);
  });

  it('avisa de error cuando la escritura de coordenadas al portapapeles falla', () => {
    clipboardCopy.mockReturnValue(false);
    const fixture = createComponent();

    (fixture.nativeElement.querySelector('.meta-copy') as HTMLElement).click();

    expect(clipboardCopy).toHaveBeenCalledTimes(1);
    expect(snackBarOpen).toHaveBeenCalledWith(
      'No se pudieron copiar las coordenadas al portapapeles',
    );
  });

  it('refleja el gimnasio recibido por input', () => {
    const other: Gym = { ...gym, id: 'gym-2', name: 'Gimnasio Sur', city: 'Shelbyville' };
    const fixture = createComponent(other);
    expect(fixture.nativeElement.querySelector('.gym-title')?.textContent?.trim()).toBe(
      'Gimnasio Sur',
    );
    expect(fixture.nativeElement.textContent).toContain('Shelbyville');
  });

  // --- distancia del filtro de cercanía (change add-geolocation-distance-filter) ---

  it('muestra la distancia con 1 decimal cuando el filtro de cercanía está activo', () => {
    const fixture = createComponent({ ...gym, distanceKm: 3.2 });

    const distance = fixture.nativeElement.querySelector('.meta-distance');
    expect(distance?.textContent?.trim()).toContain('3,2 km');
  });

  it('no muestra distancia cuando la respuesta no trae distanceKm', () => {
    const fixture = createComponent(gym);

    expect(fixture.nativeElement.querySelector('.meta-distance')).toBeNull();
    expect(fixture.nativeElement.textContent).not.toContain(' km');
  });

  it('no muestra distancia cuando distanceKm es null', () => {
    const fixture = createComponent({ ...gym, distanceKm: null });

    expect(fixture.nativeElement.querySelector('.meta-distance')).toBeNull();
  });
});
