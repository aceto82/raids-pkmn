export interface Nivel {
  /** Identificador UUID asignado por la base de datos (change migrate-gyms-to-postgres). */
  id: string;
  descripcion: string;
  icono: string;
  /** Estado del nivel en el catálogo: 'A' activo, 'I' inactivo. */
  estado: string;
}
