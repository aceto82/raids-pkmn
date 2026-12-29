import { TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { MatSelect } from '@angular/material/select';

import { ListFiltersComponent } from './list-filters.component';

describe('ListFiltersComponent', () => {
  function create(nearbyActive = false, nearbyBlocked = false) {
    const fixture = TestBed.createComponent(ListFiltersComponent);
    fixture.componentRef.setInput('cities', ['Medellín', 'Bogotá']);
    fixture.componentRef.setInput('city', '');
    fixture.componentRef.setInput('nearbyActive', nearbyActive);
    fixture.componentRef.setInput('nearbyBlocked', nearbyBlocked);
    fixture.componentRef.setInput('radiusKm', 25);
    fixture.componentRef.setInput('radiusOptions', [10, 25, 40, 55]);
    fixture.componentRef.setInput('idPrefix', 'raid');
    fixture.componentRef.setInput('nearbyAriaLabel', 'Filtrar raids cerca de mí');
    fixture.detectChanges();
    return fixture;
  }

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [ListFiltersComponent] });
  });

  it('construye los ids de los controles con el idPrefix', () => {
    const fixture = create(true);

    expect(fixture.nativeElement.querySelector('#raid-city')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('#raid-nearby')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('#raid-radius')).not.toBeNull();
  });

  it('solo muestra el selector de radio con el filtro de cercanía activo', () => {
    expect(create(false).nativeElement.querySelector('#raid-radius')).toBeNull();
    expect(create(true).nativeElement.querySelector('#raid-radius')).not.toBeNull();
  });

  it('deshabilita la ciudad con cercanía activa y el toggle cuando está bloqueado', () => {
    const active = create(true);
    expect(
      (active.nativeElement.querySelector('#raid-city') as HTMLElement).classList.contains(
        'mat-mdc-select-disabled',
      ),
    ).toBeTruthy();

    const blocked = create(false, true);
    const checkboxInput = blocked.nativeElement.querySelector(
      '#raid-nearby input',
    ) as HTMLInputElement;
    expect(checkboxInput.disabled).toBeTruthy();
  });

  it('emite cityChange al elegir una ciudad', () => {
    const fixture = create();
    const emitted: string[] = [];
    fixture.componentInstance.cityChange.subscribe((city) => emitted.push(city));

    const select = fixture.debugElement.query(By.directive(MatSelect));
    select.componentInstance.selectionChange.emit({ value: 'Bogotá' } as never);
    fixture.detectChanges();

    expect(emitted).toEqual(['Bogotá']);
  });

  it('emite nearbyToggle al alternar el checkbox', () => {
    const fixture = create();
    const emitted: boolean[] = [];
    fixture.componentInstance.nearbyToggle.subscribe((checked) => emitted.push(checked));

    const checkboxInput = fixture.nativeElement.querySelector(
      '#raid-nearby input',
    ) as HTMLInputElement;
    checkboxInput.click();
    fixture.detectChanges();

    expect(emitted).toEqual([true]);
  });

  it('emite radiusChange al elegir un radio', () => {
    const fixture = create(true);
    const emitted: number[] = [];
    fixture.componentInstance.radiusChange.subscribe((radius) => emitted.push(radius));

    const selects = fixture.debugElement.queryAll(By.directive(MatSelect));
    selects[1].componentInstance.selectionChange.emit({ value: 40 } as never);
    fixture.detectChanges();

    expect(emitted).toEqual([40]);
  });
});
