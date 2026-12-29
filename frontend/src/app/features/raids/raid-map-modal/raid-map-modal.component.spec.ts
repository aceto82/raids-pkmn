import { Mock } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';

import { RaidMapModalComponent } from './raid-map-modal.component';
import type { Gym } from '@features/gyms/models/gym';
import { Raid, toIsoWithOffset } from '@features/raids/models/raid';

describe('RaidMapModalComponent', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7.06, longitude: -73.85 },
    status: 'ACTIVO',
  };

  const raid: Raid = {
    id: 'raid-1',
    gym,
    bossId: 150,
    bossName: 'Mewtwo',
    bossTypes: ['psychic'],
    bossShiny: false,
    bossDark: false,
    sprites: null,
    level: null,
    gymColor: 'yellow',
    weatherBoosted: false,
    round: 1,
    raidTime: toIsoWithOffset(new Date(2026, 5, 27, 15, 30)),
    confirmedCount: 2,
    confirmedByMe: false,
    canDelete: false,
    createdBy: 'ana',
  };

  let closeSpy: Mock;

  function createComponent(data: Raid = raid) {
    closeSpy = vi.fn();
    TestBed.configureTestingModule({
      imports: [RaidMapModalComponent],
      providers: [
        { provide: MAT_DIALOG_DATA, useValue: { raid: data } },
        { provide: MatDialogRef, useValue: { close: closeSpy } },
        provideNoopAnimations(),
      ],
    });
    const fixture = TestBed.createComponent(RaidMapModalComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('muestra el nombre y la dirección del gimnasio', () => {
    const fixture = createComponent();

    expect(fixture.nativeElement.textContent).toContain('Gimnasio Norte');
    expect(fixture.nativeElement.textContent).toContain('Av. Siempreviva 742');
  });

  it('incrusta el mapa de OpenStreetMap centrado en las coordenadas del gimnasio', () => {
    const fixture = createComponent();

    const iframe = fixture.nativeElement.querySelector('iframe') as HTMLIFrameElement;
    expect(iframe).not.toBeNull();
    expect(iframe.src).toContain('openstreetmap.org/export/embed.html');
    expect(iframe.src).toContain('marker=7.06,-73.85');
    // El bbox (~500 m) rodea el gimnasio; se compara numéricamente por la
    // representación flotante de los límites (p. ej. -73.85499999999999).
    const bbox = iframe.src
      .match(/bbox=([^&]+)/)?.[1]
      .split(',')
      .map(Number);
    expect(bbox?.[0]).toBeCloseTo(-73.855, 6);
    expect(bbox?.[1]).toBeCloseTo(7.055, 6);
    expect(bbox?.[2]).toBeCloseTo(-73.845, 6);
    expect(bbox?.[3]).toBeCloseTo(7.065, 6);
  });

  it('el botón Cerrar cierra el modal', () => {
    const fixture = createComponent();

    const buttons = fixture.nativeElement.querySelectorAll(
      'button',
    ) as NodeListOf<HTMLButtonElement>;
    const button = Array.from(buttons).find((b) => b.textContent?.trim() === 'Cerrar');
    expect(button).toBeDefined();
    button?.click();
    expect(closeSpy).toHaveBeenCalled();
  });
});
