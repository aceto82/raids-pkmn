/**
 * Infraestructura Leaflet compartida por los mapas de la aplicación
 * (picker del formulario de gimnasio y mapa de cercanía): carga diferida de
 * Leaflet, creación del mapa con su capa de tiles de OpenStreetMap y el icono
 * por defecto. Sin dependencias de Angular: funciones puras, como el resto de
 * `shared/utils`.
 */

/** Centro por defecto (Bucaramanga) cuando aún no hay coordenada. */
export interface LeafletCenter {
  latitude: number;
  longitude: number;
}

export const DEFAULT_CENTER: LeafletCenter = {
  latitude: 7.1193,
  longitude: -73.1198,
};

/** Leaflet cargado bajo su forma `default` o su forma de módulo. */
export type LeafletModule = typeof import('leaflet');

/** URL del tile de OpenStreetMap (datos ODbL). */
const TILE_URL = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';

/**
 * Icono por defecto de Leaflet autohospedado: las imágenes se copian al
 * despliegue desde `node_modules/leaflet/dist/images/` vía `assets` en
 * `angular.json`, de modo que la versión servida sigue a la dependencia.
 */
const MARKER_ICON_URL = '/leaflet/marker-icon.png';
const MARKER_SHADOW_URL = '/leaflet/marker-shadow.png';

/**
 * Carga Leaflet de forma diferida (import dinámico) y normaliza el módulo a
 * su forma con `default`, para no pesar en el bundle inicial.
 */
export async function loadLeaflet(): Promise<LeafletModule> {
  const leafletModule = await import('leaflet');
  return (leafletModule as { default?: LeafletModule }).default ?? leafletModule;
}

/**
 * Crea el mapa sobre el contenedor con su capa de tiles de OpenStreetMap.
 *
 * Si la carga diferida resuelve con el componente ya destruido
 * (`isDestroyed()`), retorna `null` en lugar de inicializar el mapa sobre un
 * contenedor desmontado. La capa de tiles añade su atribución de los datos
 * ODbL de OpenStreetMap (el control de atribución de Leaflet está activo por
 * defecto y además añade su propio crédito a Leaflet).
 */
export async function createLeafletMap(
  container: HTMLElement,
  center: LeafletCenter,
  zoom: number,
  isDestroyed: () => boolean,
): Promise<{ L: LeafletModule; map: import('leaflet').Map } | null> {
  const L = await loadLeaflet();
  if (isDestroyed()) return null;
  const map = L.map(container).setView([center.latitude, center.longitude], zoom);
  L.tileLayer(TILE_URL, {
    maxZoom: 19,
    attribution:
      '© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
  }).addTo(map);
  return { L, map };
}

/** Icono por defecto del marcador (pin estándar de Leaflet, autohospedado). */
export function defaultIcon(L: LeafletModule): L.Icon {
  return L.icon({
    iconUrl: MARKER_ICON_URL,
    shadowUrl: MARKER_SHADOW_URL,
    iconSize: [25, 41],
    iconAnchor: [12, 41],
  });
}
