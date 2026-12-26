import { HttpResourceRef } from '@angular/common/http';
import { computed, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { deriveCities } from './cities-resource';

/** Recurso falso configurable por test. */
function fakeResource<T>(status: () => string, value: () => T | undefined): HttpResourceRef<T> {
  return {
    status: computed(() => status() as 'idle' | 'loading' | 'error' | 'resolved'),
    value,
    isLoading: () => false,
    hasValue: () => value() !== undefined,
    asReadonly: () => ({}) as unknown as HttpResourceRef<T>,
  } as unknown as HttpResourceRef<T>;
}

describe('deriveCities', () => {
  it('devuelve la lista cuando el recurso se resuelve', () => {
    TestBed.runInInjectionContext(() => {
      const cities = signal<string[]>(['Barrancabermeja', 'Bucaramanga']);
      const resource = fakeResource<string[]>(() => 'resolved', cities);
      const derived = deriveCities(resource);
      expect(derived.cities()).toEqual(['Barrancabermeja', 'Bucaramanga']);
      expect(derived.citiesError()).toBeFalsy();
    });
  });

  it('en error devuelve lista vacía y citiesError verdadero', () => {
    TestBed.runInInjectionContext(() => {
      const resource = fakeResource<string[]>(
        () => 'error',
        () => undefined,
      );
      const derived = deriveCities(resource);
      expect(derived.cities()).toEqual([]);
      expect(derived.citiesError()).toBeTruthy();
    });
  });

  it('devuelve lista vacía mientras no hay valor', () => {
    TestBed.runInInjectionContext(() => {
      const resource = fakeResource<string[]>(
        () => 'loading',
        () => undefined,
      );
      const derived = deriveCities(resource);
      expect(derived.cities()).toEqual([]);
      expect(derived.citiesError()).toBeFalsy();
    });
  });
});
