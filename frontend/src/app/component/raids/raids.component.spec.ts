import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Subject, of, throwError } from 'rxjs';

import { RaidsComponent } from './raids.component';
import { RaidMapModalComponent } from './raid-map-modal.component';
import { RaidsService } from '../../service/raids.service';
import { RaidRealtimeService } from '../../service/raid-realtime.service';
import { Gym } from '../../models/gym';
import { Raid, RaidPage, RaidRealtimeEvent, toIsoWithOffset } from '../../models/raid';

describe('RaidsComponent', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7.06, longitude: -73.85 },
  };

  const raid: Raid = {
    id: 'raid-1',
    gym,
    bossId: 150,
    bossName: 'Mewtwo',
    bossTypes: ['psychic', 'fighting'],
    bossShiny: false,
    bossDark: true,
    sprites: { front_default: 'https://sprite/front.png', front_shiny: 'https://sprite/shiny.png' },
    level: { id: 'nivel-5', description: 'Nivel 5', icon: 'star', status: 'A' },
    gymColor: 'yellow',
    weatherBoosted: false,
    round: 1,
    raidTime: toIsoWithOffset(new Date(2026, 5, 27, 15, 30)),
    confirmedCount: 2,
    confirmedByMe: false,
    canDelete: false,
    createdBy: 'ana',
  };

  let raidsServiceMock: {
    listRaids: jasmine.Spy;
    confirmAttendance: jasmine.Spy;
    unconfirmAttendance: jasmine.Spy;
    deleteRaid: jasmine.Spy;
  };
  let events: Subject<RaidRealtimeEvent>;
  let resync: Subject<void>;
  let dialogOpen: jasmine.Spy;
  let snackBarOpen: jasmine.Spy;
  let fixture: ComponentFixture<RaidsComponent>;

  function create(list: Raid[] = [raid], totalPages = 1): ComponentFixture<RaidsComponent> {
    const page: RaidPage = {
      content: list,
      totalPages,
      totalElements: list.length,
      pageNumber: 0,
      pageSize: 8,
    };
    raidsServiceMock.listRaids.and.returnValue(of(page));
    const created = TestBed.createComponent(RaidsComponent);
    created.detectChanges();
    fixture = created;
    return created;
  }

  beforeEach(() => {
    events = new Subject<RaidRealtimeEvent>();
    resync = new Subject<void>();
    // Retornos por defecto para que cualquier clic en confirmar/quitar tenga
    // una respuesta; los tests que necesiten otro comportamiento la sobreescriben.
    raidsServiceMock = {
      listRaids: jasmine.createSpy('listRaids'),
      confirmAttendance: jasmine
        .createSpy('confirmAttendance')
        .and.returnValue(of({ ...raid, confirmedCount: 3, confirmedByMe: true })),
      unconfirmAttendance: jasmine
        .createSpy('unconfirmAttendance')
        .and.returnValue(of({ ...raid, confirmedCount: 2, confirmedByMe: false })),
      deleteRaid: jasmine.createSpy('deleteRaid').and.returnValue(of(undefined)),
    };
    dialogOpen = jasmine.createSpy('open');
    snackBarOpen = jasmine.createSpy('open');
    TestBed.configureTestingModule({
      imports: [RaidsComponent],
      providers: [
        { provide: RaidsService, useValue: raidsServiceMock },
        { provide: RaidRealtimeService, useValue: { events, resync } },
        { provide: MatDialog, useValue: { open: dialogOpen } },
        { provide: MatSnackBar, useValue: { open: snackBarOpen } },
        provideNoopAnimations(),
      ],
    });
  });

  afterEach(() => {
    fixture?.destroy();
  });

  it('muestra las raids activas con jefe, gimnasio, hora y confirmados', () => {
    create();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Mewtwo');
    expect(text).toContain('Gimnasio Norte');
    expect(text).toContain('Av. Siempreviva 742');
    expect(text).toContain('Nivel 5');
    expect(text).toContain('3:30 PM');
    expect(text).toContain('2 confirmados');
    // Badges del jefe oscuro y tipos con sus etiquetas en español.
    expect(text).toContain('Oscuro');
    expect(text).toContain('Psíquico');
    expect(text).toContain('Lucha');
  });

  it('muestra el estado vacío cuando no hay raids activas', () => {
    create([]);

    expect(fixture.nativeElement.textContent).toContain('No hay raids convocadas por ahora.');
  });

  it('no muestra el botón de eliminar cuando la raid no es del usuario actual', () => {
    create();

    expect(fixture.nativeElement.querySelector('.delete-button')).toBeNull();
  });

  it('muestra el botón de eliminar al creador y elimina la raid de la lista', () => {
    create([{ ...raid, canDelete: true }]);

    const button = fixture.nativeElement.querySelector('.delete-button') as HTMLButtonElement;
    expect(button).toBeTruthy();
    button.click();
    fixture.detectChanges();

    expect(raidsServiceMock.deleteRaid).toHaveBeenCalledWith('raid-1');
    expect(fixture.nativeElement.querySelector('.raid-card')).toBeNull();
    expect(snackBarOpen).toHaveBeenCalled();
  });

  it('restaura la raid y avisa si eliminar falla', () => {
    raidsServiceMock.deleteRaid.and.returnValue(throwError(() => ({ status: 500 })));
    create([{ ...raid, canDelete: true }]);

    const button = fixture.nativeElement.querySelector('.delete-button') as HTMLButtonElement;
    button.click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.raid-card')).not.toBeNull();
    expect(snackBarOpen).toHaveBeenCalled();
  });

  it('muestra el estado de error si falla la carga', () => {
    raidsServiceMock.listRaids.and.returnValue(throwError(() => new Error('caída')));
    fixture = TestBed.createComponent(RaidsComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No se pudo cargar la lista de raids.');
  });

  it('muestra el spinner mientras carga', () => {
    raidsServiceMock.listRaids.and.returnValue(new Subject<RaidPage>());
    fixture = TestBed.createComponent(RaidsComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('mat-spinner')).not.toBeNull();
  });

  it('recarga la página visible cuando llega raid_created', () => {
    create();
    expect(raidsServiceMock.listRaids).toHaveBeenCalledTimes(1);

    events.next({ type: 'raid_created', data: { ...raid, id: 'raid-2', bossName: 'Rayquaza' } });
    fixture.detectChanges();

    // Con paginación en servidor la raid nueva puede caer en cualquier página:
    // el componente recarga la página visible en vez de insertarla a mano.
    expect(raidsServiceMock.listRaids).toHaveBeenCalledTimes(2);
    expect(raidsServiceMock.listRaids).toHaveBeenCalledWith(0, 8);
  });

  it('actualiza el conteo cuando llega raid_attendance_changed', () => {
    create();

    events.next({ type: 'raid_attendance_changed', data: { raidId: 'raid-1', confirmedCount: 9 } });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.raid-count')?.textContent).toContain(
      '9 confirmados',
    );
  });

  it('quita la tarjeta cuando llega raid_deleted', () => {
    create();

    events.next({ type: 'raid_deleted', data: { raidId: 'raid-1' } });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('.raid-card').length).toBe(0);
    expect(fixture.nativeElement.textContent).toContain('No hay raids convocadas por ahora.');
  });

  it('recarga la lista cuando el stream se resincroniza', () => {
    create();
    expect(raidsServiceMock.listRaids).toHaveBeenCalledTimes(1);

    resync.next();

    expect(raidsServiceMock.listRaids).toHaveBeenCalledTimes(2);
  });

  it('no muestra el paginador cuando hay una sola página', () => {
    create();

    expect(fixture.nativeElement.querySelector('.pager')).toBeNull();
  });

  it('muestra el paginador y navega a la página siguiente consultando el backend', () => {
    create([raid], 3);

    const pager = fixture.nativeElement.querySelector('.pager');
    expect(pager).not.toBeNull();

    const nextButton = fixture.nativeElement.querySelector(
      '.pager [aria-label="Página siguiente"]',
    ) as HTMLButtonElement;
    nextButton.click();
    fixture.detectChanges();

    expect(raidsServiceMock.listRaids.calls.mostRecent().args).toEqual([1, 8]);
    expect(fixture.componentInstance.page()).toBe(1);
  });

  it('acota la navegación a las páginas existentes', () => {
    create([raid], 2);

    fixture.componentInstance.gotoPage(99);

    expect(fixture.componentInstance.page()).toBe(1);
    expect(raidsServiceMock.listRaids.calls.mostRecent().args).toEqual([1, 8]);
  });

  it('confirmar asistencia incrementa el conteo y el botón pasa a quitar', () => {
    raidsServiceMock.confirmAttendance.and.returnValue(
      of({ ...raid, confirmedCount: 3, confirmedByMe: true }),
    );
    create();

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(raidsServiceMock.confirmAttendance).toHaveBeenCalledWith('raid-1');
    expect(fixture.nativeElement.querySelector('.raid-count')?.textContent).toContain(
      '3 confirmados',
    );
    expect(fixture.nativeElement.querySelector('.confirm-button')?.textContent).toContain(
      'Quitar confirmación',
    );
  });

  it('quitar confirmación decrementa el conteo y el botón vuelve a confirmar', () => {
    raidsServiceMock.unconfirmAttendance.and.returnValue(
      of({ ...raid, confirmedCount: 2, confirmedByMe: false }),
    );
    create([{ ...raid, confirmedCount: 3, confirmedByMe: true }]);

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(raidsServiceMock.unconfirmAttendance).toHaveBeenCalledWith('raid-1');
    expect(fixture.nativeElement.querySelector('.raid-count')?.textContent).toContain(
      '2 confirmados',
    );
    expect(fixture.nativeElement.querySelector('.confirm-button')?.textContent).toContain(
      'Confirmar asistencia',
    );
  });

  it('revierte la confirmación optimista y avisa si el servidor falla', () => {
    raidsServiceMock.confirmAttendance.and.returnValue(throwError(() => ({ status: 500 })));
    create();

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.raid-count')?.textContent).toContain(
      '2 confirmados',
    );
    expect(fixture.nativeElement.querySelector('.confirm-button')?.textContent).toContain(
      'Confirmar asistencia',
    );
    expect(snackBarOpen).toHaveBeenCalled();
  });

  it('el clic en confirmar no abre el modal de mapa', () => {
    create();

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();

    expect(dialogOpen).not.toHaveBeenCalled();
  });

  it('el clic en la tarjeta abre el modal de mapa con la raid', () => {
    create();

    (fixture.nativeElement.querySelector('.raid-card') as HTMLElement).click();

    expect(dialogOpen).toHaveBeenCalledOnceWith(
      RaidMapModalComponent,
      jasmine.objectContaining({ data: raid }),
    );
  });
});
