import type { Map as LeafletMap } from 'leaflet';

import type { LeafletModule } from './leaflet';
import { createLeafletMap, DEFAULT_CENTER, defaultIcon, loadLeaflet } from './leaflet';

/** Crea el contenedor y lo adjunta al DOM (Leaflet requiere tamaño real). */
function createContainer(): HTMLElement {
  const container = document.createElement('div');
  container.style.width = '200px';
  container.style.height = '200px';
  document.body.appendChild(container);
  return container;
}

function removeContainer(container: HTMLElement): void {
  container.remove();
}

describe('leaflet utils', () => {
  let container: HTMLElement | null = null;
  let map: LeafletMap | null = null;

  afterEach(() => {
    map?.remove();
    map = null;
    if (container) removeContainer(container);
    container = null;
  });

  it('loadLeaflet retorna el módulo con su forma normalizada', async () => {
    const L: LeafletModule = await loadLeaflet();

    expect(L).toBeDefined();
    expect(typeof L.map).toBe('function');
    expect(typeof L.icon).toBe('function');
  });

  it('createLeafletMap crea el mapa con su capa de tiles', async () => {
    container = createContainer();

    const created = await createLeafletMap(container, DEFAULT_CENTER, 15, () => false);
    expect(created).not.toBeNull();

    map = created!.map;
    // Leaflet añade la clase de contenedor al propio elemento.
    expect(container.classList.contains('leaflet-container')).toBeTruthy();
    // La capa de tiles se añade al mapa.
    expect(container.querySelector('.leaflet-tile-pane')).not.toBeNull();
  });

  it('createLeafletMap no crea el mapa si isDestroyed retorna true', async () => {
    container = createContainer();

    const created = await createLeafletMap(container, DEFAULT_CENTER, 15, () => true);

    expect(created).toBeNull();
    expect(container.classList.contains('leaflet-container')).toBeFalsy();
  });

  it('defaultIcon usa rutas locales autohospedadas y conserva tamaño y ancla', () => {
    // Stub mínimo: `defaultIcon` solo usa `L.icon`, que en runtime devuelve el
    // objeto de opciones dentro de `icon.options`.
    const iconStub = { icon: (options: Record<string, unknown>) => ({ options }) };
    const icon = defaultIcon(iconStub as unknown as LeafletModule);

    // Las URLs se conservan en `options` (así las consume el marcador).
    // Los iconos se sirven desde el propio despliegue, no desde un CDN.
    expect(icon.options.iconUrl).toBe('/leaflet/marker-icon.png');
    expect(icon.options.shadowUrl).toBe('/leaflet/marker-shadow.png');
    expect(icon.options.iconUrl).not.toContain('http');
    expect(icon.options.shadowUrl).not.toContain('http');
    // Paridad con el pin estándar de Leaflet (las propiedades viven en `options`).
    expect(icon.options.iconSize).toEqual([25, 41]);
    expect(icon.options.iconAnchor).toEqual([12, 41]);
  });
});
