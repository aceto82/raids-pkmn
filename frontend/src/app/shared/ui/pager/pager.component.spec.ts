import { TestBed } from '@angular/core/testing';

import { PagerComponent } from './pager.component';

describe('PagerComponent', () => {
  function create(page: number, totalPages: number, ariaLabel = 'Paginación de prueba') {
    const fixture = TestBed.createComponent(PagerComponent);
    fixture.componentRef.setInput('page', page);
    fixture.componentRef.setInput('totalPages', totalPages);
    fixture.componentRef.setInput('ariaLabel', ariaLabel);
    fixture.detectChanges();
    return fixture;
  }

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [PagerComponent] });
  });

  it('no renderiza nada con una sola página', () => {
    const fixture = create(0, 1);

    expect(fixture.nativeElement.querySelector('.pager')).toBeNull();
  });

  it('no renderiza nada sin páginas', () => {
    const fixture = create(0, 0);

    expect(fixture.nativeElement.querySelector('.pager')).toBeNull();
  });

  it('muestra la ventana de hasta 5 números centrada en la página actual', () => {
    const fixture = create(2, 10);

    const numbers = Array.from(
      fixture.nativeElement.querySelectorAll('.pager-number') as NodeListOf<HTMLButtonElement>,
    ).map((b) => b.textContent?.trim());
    // Ventana centrada en la página 3 (índice 2): páginas 1..5; el total (10)
    // aparece aparte por el gap final.
    expect(numbers).toEqual(['1', '2', '3', '4', '5', '10']);
    const active = fixture.nativeElement.querySelector('.pager-number.active');
    expect(active?.textContent?.trim()).toBe('3');
  });

  it('acota la ventana al inicio y al final del listado', () => {
    const first = create(0, 10);
    const firstNumbers = Array.from(
      first.nativeElement.querySelectorAll('.pager-number') as NodeListOf<HTMLButtonElement>,
    ).map((b) => b.textContent?.trim());
    expect(firstNumbers.slice(0, 5)).toEqual(['1', '2', '3', '4', '5']);

    const last = create(9, 10);
    const lastNumbers = Array.from(
      last.nativeElement.querySelectorAll('.pager-number') as NodeListOf<HTMLButtonElement>,
    ).map((b) => b.textContent?.trim());
    // Ventana de índices 5..9 (etiquetas 6..10); sin botón de total porque la
    // ventana ya incluye la última página, pero sí con la raya inicial.
    expect(lastNumbers).toEqual(['6', '7', '8', '9', '10']);
    expect(last.nativeElement.querySelectorAll('.pager-dash').length).toBe(1);
  });

  it('muestra la raya separadora inicial cuando hay páginas ocultas antes', () => {
    const fixture = create(4, 10);

    expect(fixture.nativeElement.querySelector('.pager-dash')).not.toBeNull();
  });

  it('deshabilita el chevron anterior en la primera página y el siguiente en la última', () => {
    const first = create(0, 3);
    const prev = first.nativeElement.querySelector(
      '[aria-label="Página anterior"]',
    ) as HTMLButtonElement;
    const next = first.nativeElement.querySelector(
      '[aria-label="Página siguiente"]',
    ) as HTMLButtonElement;
    expect(prev.disabled).toBeTruthy();
    expect(next.disabled).toBeFalsy();

    const last = create(2, 3);
    const lastPrev = last.nativeElement.querySelector(
      '[aria-label="Página anterior"]',
    ) as HTMLButtonElement;
    const lastNext = last.nativeElement.querySelector(
      '[aria-label="Página siguiente"]',
    ) as HTMLButtonElement;
    expect(lastPrev.disabled).toBeFalsy();
    expect(lastNext.disabled).toBeTruthy();
  });

  it('emite pageChange con el destino al hacer click en un número', () => {
    const fixture = create(0, 10);
    const emitted: number[] = [];
    fixture.componentInstance.pageChange.subscribe((p) => emitted.push(p));

    const target = Array.from(
      fixture.nativeElement.querySelectorAll('.pager-number') as NodeListOf<HTMLButtonElement>,
    ).find((b) => b.textContent?.trim() === '4')!;
    target.click();

    expect(emitted).toEqual([3]);
  });

  it('emite pageChange con la página anterior y la siguiente desde los chevrons', () => {
    const fixture = create(1, 5);
    const emitted: number[] = [];
    fixture.componentInstance.pageChange.subscribe((p) => emitted.push(p));

    (
      fixture.nativeElement.querySelector('[aria-label="Página anterior"]') as HTMLButtonElement
    ).click();
    (
      fixture.nativeElement.querySelector('[aria-label="Página siguiente"]') as HTMLButtonElement
    ).click();

    expect(emitted).toEqual([0, 2]);
  });

  it('emite la última página al hacer click en el total tras el gap final', () => {
    const fixture = create(0, 10);
    const emitted: number[] = [];
    fixture.componentInstance.pageChange.subscribe((p) => emitted.push(p));

    const lastNumber = Array.from(
      fixture.nativeElement.querySelectorAll('.pager-number') as NodeListOf<HTMLButtonElement>,
    ).find((b) => b.textContent?.trim() === '10')!;
    lastNumber.click();

    expect(emitted).toEqual([9]);
  });

  it('usa la etiqueta aria recibida', () => {
    const fixture = create(0, 2, 'Paginación de raids');

    expect(fixture.nativeElement.querySelector('nav')?.getAttribute('aria-label')).toBe(
      'Paginación de raids',
    );
  });
});
