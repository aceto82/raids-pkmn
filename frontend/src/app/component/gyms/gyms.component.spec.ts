import { fakeAsync, tick } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { MatSnackBarModule } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { Clipboard } from '@angular/cdk/clipboard';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { GymsComponent } from './gyms.component';
import { GymsService } from '../../service/gyms.service';
import { GymsListStore } from '../../store/gyms-list.store';
import { Gym, GymPageResponse } from '../../models/gym';

describe('GymsComponent', () => {
  let listGymsSpy: jasmine.Spy;
  let store: InstanceType<typeof GymsListStore>;

  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Springfield',
    coordinates: { latitude: 1, longitude: 2 },
  };

  const pageResponse: GymPageResponse = {
    content: [gym],
    totalPages: 3,
    totalElements: 17,
    pageNumber: 0,
    pageSize: 8,
  };

  beforeEach(() => {
    listGymsSpy = jasmine.createSpy('listGyms').and.returnValue(of(pageResponse));
    TestBed.configureTestingModule({
      imports: [GymsComponent, MatSnackBarModule],
      providers: [
        { provide: GymsService, useValue: { listGyms: listGymsSpy } },
        { provide: Router, useValue: { navigate: jasmine.createSpy('navigate') } },
        { provide: Clipboard, useValue: { copy: jasmine.createSpy('copy').and.returnValue(true) } },
        provideNoopAnimations(),
      ],
    });
    store = TestBed.inject(GymsListStore);
  });

  it('primera visita: carga la primera página desde el servidor', fakeAsync(() => {
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    tick(400);
    expect(listGymsSpy).toHaveBeenCalledOnceWith(0, 8, undefined);
    expect(fixture.componentInstance.gyms()).toEqual([gym]);
    expect(fixture.componentInstance.totalPages()).toBe(3);
  }));

  it('restauración: con cache no llama al servidor y pinta la lista guardada', fakeAsync(() => {
    store.setSearch('parque');
    store.setResults([gym], 2, 5);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    tick(400);
    expect(listGymsSpy).not.toHaveBeenCalled();
    expect(fixture.componentInstance.gyms()).toEqual([gym]);
    expect(fixture.componentInstance.page()).toBe(2);
    expect(fixture.componentInstance.search()).toBe('parque');
    expect(fixture.componentInstance.loading()).toBeFalse();
  }));

  it('búsqueda: resetea la página a 0, consulta con debounce y actualiza el store', fakeAsync(() => {
    store.setResults([gym], 2, 5);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    const input = fixture.nativeElement.querySelector('#gym-search') as HTMLInputElement;
    input.value = 'norte';
    input.dispatchEvent(new Event('input'));
    expect(store.page()).toBe(0);
    expect(listGymsSpy).not.toHaveBeenCalled();
    tick(400);
    expect(listGymsSpy).toHaveBeenCalledOnceWith(0, 8, 'norte');
    expect(store.hasCache()).toBeTrue();
  }));

  it('cambio de página: actualiza el estado conservado con la respuesta fresca', fakeAsync(() => {
    store.setResults([gym], 0, 5);
    const otherGym: Gym = { ...gym, id: 'gym-2', name: 'Gimnasio Sur' };
    listGymsSpy.and.returnValue(of({ ...pageResponse, content: [otherGym], pageNumber: 1 }));
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    tick(400);
    fixture.componentInstance.gotoPage(1);
    tick();
    expect(store.page()).toBe(1);
    expect(store.gyms()).toEqual([otherGym]);
  }));

  it('error de fetch: no toca el estado conservado y muestra error', fakeAsync(() => {
    store.setResults([gym], 1, 5);
    listGymsSpy.and.returnValue(throwError(() => new Error('fail')));
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    fixture.componentInstance.gotoPage(2);
    tick();
    expect(fixture.componentInstance.error()).toBeTrue();
    expect(store.gyms()).toEqual([gym]);
    expect(store.page()).toBe(2);
  }));

  it('restauración con scroll: desplaza suavemente a la posición guardada', fakeAsync(() => {
    const scrollToSpy = spyOn(window, 'scrollTo');
    store.setResults([gym], 0, 5);
    store.setScroll(480);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    tick();
    expect(scrollToSpy.calls.count()).toBe(1);
    expect(scrollToSpy.calls.mostRecent().args[0] as ScrollToOptions).toEqual({
      top: 480,
      behavior: 'smooth',
    });
  }));
});
