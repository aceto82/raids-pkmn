/**
 * Semilado del bbox (en grados, ~500 m) que define el zoom del mapa embebido.
 */
const OSM_EMBED_BBOX_DELTA = 0.005;

/**
 * Genera la URL del mapa de OpenStreetMap embebible en un iframe
 * (`export/embed.html`; la página principal bloquea el embedding vía CSP).
 * El bbox (~500 m) define el zoom y `marker` sitúa el punto de interés.
 */
export function buildOsmEmbedUrl(latitude: number, longitude: number): string {
  const west = longitude - OSM_EMBED_BBOX_DELTA;
  const south = latitude - OSM_EMBED_BBOX_DELTA;
  const east = longitude + OSM_EMBED_BBOX_DELTA;
  const north = latitude + OSM_EMBED_BBOX_DELTA;
  return (
    `https://www.openstreetmap.org/export/embed.html` +
    `?bbox=${west},${south},${east},${north}&layer=transportmap&marker=${latitude},${longitude}`
  );
}
