export interface Level {
  /** Identificador UUID asignado por la base de datos (change migrate-gyms-to-postgres). */
  id: string;
  description: string;
  icon: string;
  /** Estado del nivel en el catálogo: 'A' activo, 'I' inactivo. */
  status: string;
}
