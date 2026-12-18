import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ListStateComponent } from './list-state.component';

describe('ListStateComponent', () => {
  function createComponent(): {
    fixture: ComponentFixture<ListStateComponent>;
    element: HTMLElement;
  } {
    TestBed.configureTestingModule({
      imports: [ListStateComponent],
      providers: [provideNoopAnimations()],
    });
    const fixture = TestBed.createComponent(ListStateComponent);
    fixture.detectChanges();
    return { fixture, element: fixture.nativeElement as HTMLElement };
  }

  it('la variante loading muestra el spinner y ningún ícono ni mensaje', () => {
    const { fixture, element } = createComponent();
    fixture.componentRef.setInput('variant', 'loading');
    fixture.detectChanges();
    expect(element.querySelector('mat-spinner')).not.toBeNull();
    expect(element.querySelector('mat-icon')).toBeNull();
    expect(element.querySelector('p')).toBeNull();
  });

  it('la variante error muestra el ícono, el mensaje y la clase de error', () => {
    const { fixture, element } = createComponent();
    fixture.componentRef.setInput('variant', 'error');
    fixture.componentRef.setInput('icon', 'cloud_off');
    fixture.componentRef.setInput('message', 'No se pudo cargar la lista.');
    fixture.detectChanges();
    expect(element.querySelector('mat-spinner')).toBeNull();
    expect(element.querySelector('.state.error')).not.toBeNull();
    expect(element.querySelector('mat-icon')?.textContent?.trim()).toBe('cloud_off');
    expect(element.textContent).toContain('No se pudo cargar la lista.');
  });

  it('la variante empty muestra ícono, mensaje y hint cuando existe', () => {
    const { fixture, element } = createComponent();
    fixture.componentRef.setInput('variant', 'empty');
    fixture.componentRef.setInput('icon', 'emoji_events');
    fixture.componentRef.setInput('message', 'No hay raids convocadas por ahora.');
    fixture.componentRef.setInput('hint', 'Crea la primera desde un gimnasio.');
    fixture.detectChanges();
    expect(element.querySelector('.state.empty')).not.toBeNull();
    expect(element.querySelector('mat-icon')?.textContent?.trim()).toBe('emoji_events');
    expect(element.querySelector('.state-hint')?.textContent?.trim()).toBe(
      'Crea la primera desde un gimnasio.',
    );
  });

  it('sin hint no renderiza el párrafo secundario', () => {
    const { fixture, element } = createComponent();
    fixture.componentRef.setInput('variant', 'empty');
    fixture.componentRef.setInput('message', 'No hay gimnasios disponibles.');
    fixture.detectChanges();
    expect(element.querySelector('.state-hint')).toBeNull();
    expect(element.querySelectorAll('p').length).toBe(1);
  });

  it('el ícono por defecto es search_off', () => {
    const { element } = createComponent();
    expect(element.querySelector('mat-icon')?.textContent?.trim()).toBe('search_off');
  });
});
