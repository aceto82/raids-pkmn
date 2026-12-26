import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';

import { GeolocationService, type GeoPosition, type NearbyFilter } from './geolocation.service';

/**
 * Estado del permiso/obtención de ubicación (change add-geolocation-distance-filter):
 *
 * - `idle`: sin intento todavía.
 * - `granted`: posición obtenida y filtro activo.
 * - `denied`: el navegador denegó el permiso (o falló la obtención): el toggle
 *   queda deshabilitado con aviso.
 * - `unavailable`: la geolocalización no está disponible (contexto no seguro o
 *   API ausente): el toggle se muestra deshabilitado sin intentar obtenerla.
 */
export type LocationPermissionState = 'idle' | 'granted' | 'denied' | 'unavailable';

/** Radios elegibles del filtro de cercanía en km (la lista blanca del backend). */
export const RADIUS_OPTIONS_KM = [10, 25, 40, 55] as const;

/** Radio inicial del filtro de cercanía (km). */
export const DEFAULT_RADIUS_KM = 40;

export interface LocationState {
  /** El filtro de cercanía está activo (solo con posición obtenida). */
  enabled: boolean;
  /** Última posición obtenida; `null` hasta el primer intento exitoso. */
  position: GeoPosition | null;
  /** Radio activo del filtro en km. */
  radiusKm: number;
  /** Estado del permiso/obtención de ubicación. */
  permission: LocationPermissionState;
}

const initialState: LocationState = {
  enabled: false,
  position: null,
  radiusKm: DEFAULT_RADIUS_KM,
  permission: 'idle',
};

/**
 * Store de ubicación compartido entre los listados de gimnasios y raids
 * (design add-geolocation-distance-filter, decisión 6): posición, radio y
 * estado de permiso viven aquí para que ambos listados consuman el mismo estado
 * y el toggle se mantenga coherente entre pantallas.
 */
export const LocationStore = signalStore(
  { providedIn: 'root' },
  withState<LocationState>(initialState),
  withComputed((store, geolocation = inject(GeolocationService)) => {
    /**
     * El toggle «Cerca de mí» queda deshabilitado cuando la geolocalización no
     * está disponible o el permiso fue denegado (requisitos "Permiso denegado"
     * y "Geolocalización no disponible"); el resto del listado sigue
     * funcionando. Derivación compartida por los listados de gimnasios y raids
     * (change deduplicate-raids-gyms-listings): antes estaba duplicada en ambos
     * componentes con el mismo cuerpo.
     */
    const nearbyBlocked = computed(
      () => !geolocation.isSupported() || store.permission() === 'denied',
    );
    /**
     * Aviso mostrado cuando el filtro de cercanía no puede usarse; `null` si no
     * aplica (mismo texto que usaban los dos componentes duplicados). La
     * disponibilidad se lee del servicio, igual que `nearbyBlocked`.
     */
    const nearbyWarning = computed<string | null>(() => {
      if (!geolocation.isSupported()) {
        return 'La geolocalización no está disponible en este contexto.';
      }
      if (store.permission() === 'denied') {
        return 'No pudimos obtener tu ubicación. Revisa los permisos de ubicación del navegador para usar «Cerca de mí».';
      }
      return null;
    });
    /**
     * Filtro de cercanía que viaja en las peticiones de listado: `null` si el
     * filtro no está activo o aún no hay posición.
     */
    const currentNearby = computed<NearbyFilter | null>(() => {
      const position = store.position();
      if (!store.enabled() || position === null) {
        return null;
      }
      return {
        lat: position.latitude,
        lng: position.longitude,
        radiusKm: store.radiusKm(),
      };
    });
    return {
      /** La geolocalización puede intentarse (API disponible + contexto seguro). */
      available: computed(() => geolocation.isSupported()),
      nearbyBlocked,
      nearbyWarning,
      currentNearby,
    };
  }),
  withMethods((store, geolocation = inject(GeolocationService)) => ({
    /**
     * Activa el filtro de cercanía pidiendo la posición al navegador.
     *
     * @returns `true` si la posición se obtuvo y el filtro quedó activo;
     * `false` si el permiso fue denegado o la ubicación no está disponible
     * (el estado del store queda en `denied`/`unavailable` y el toggle se
     * deshabilita con aviso).
     */
    async activate(): Promise<boolean> {
      if (!geolocation.isSupported()) {
        patchState(store, { permission: 'unavailable', enabled: false });
        return false;
      }
      try {
        const position = await geolocation.getCurrentPosition();
        patchState(store, { permission: 'granted', position, enabled: true });
        return true;
      } catch {
        // Cualquier fallo (permiso denegado, timeout, posición no disponible)
        // deja el control deshabilitado con aviso; el resto del listado sigue
        // funcionando sin filtro de ubicación.
        patchState(store, { permission: 'denied', enabled: false });
        return false;
      }
    },

    /**
     * Desactiva el filtro sin borrar la posición obtenida: reactivarlo no
     * vuelve a preguntar al navegador.
     */
    deactivate(): void {
      patchState(store, { enabled: false });
    },

    /** Cambia el radio activo del filtro (la paginación la resetea el listado). */
    setRadius(radiusKm: number): void {
      patchState(store, { radiusKm });
    },
  })),
);
