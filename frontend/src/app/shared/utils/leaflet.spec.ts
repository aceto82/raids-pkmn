import type { Map as LeafletMap } from 'leaflet';

import type { LeafletModule } from './leaflet';
import { createLeafletMap, DEFAULT_CENTER, loadLeaflet } from './leaflet';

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
});
