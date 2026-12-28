/**
 * Equipos de la cuenta principal en el juego (change add-user-profile,
 * backend). Se serializan en minúsculas en la API (`red`, `yellow`, `blue`);
 * `white` queda excluido porque es un color de gimnasio, no de cuenta.
 */
export type Team = 'red' | 'yellow' | 'blue';

/**
 * Perfil opcional del usuario autenticado. `null` en cualquier campo indica
 * «sin definir»: el backend nunca devuelve un perfil vacío como error, y la
 * consulta `GET /api/v1/users/me` responde 200 con ambos `null` si el usuario
 * todavía no guardó nada.
 */
export interface UserProfile {
  /** Ciudad de preferencia; sin definir (`null`) o hasta 100 caracteres. */
  preferredCity: string | null;
  /** Equipo del juego; sin definir (`null`) o uno de los tres equipos. */
  team: Team | null;
}

/**
 * Cuerpo del `PATCH /api/v1/users/me`: reemplazo completo de los dos campos
 * opcionales. Un campo omitido o `null` queda «sin definir» en el servidor,
 * de modo que la UI siempre envía el objeto completo.
 */
export interface UserProfileUpdateRequest {
  preferredCity: string | null;
  team: Team | null;
}
