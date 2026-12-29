/**
 * Ruta pública de detalle de una raid (`/raids/:id`, change
 * add-public-raid-share-view): se alcanza sin sesión y sin enlace en el navbar.
 *
 * El reconocimiento vive en un único helper porque dos mecanismos dependen de él:
 * el stream SSE no se abre en esta ruta y ningún 401 redirige a login desde ella
 * (un visitante anónimo no debe perder la vista por no tener sesión). Si el
 * patrón viviera duplicado en cada consumidor, una divergencia reintroduciría
 * la redirección no deseada.
 */
export const PUBLIC_RAID_PATH_PATTERN = /^\/raids\/[^/?#]+/;

/** True si `path` (pathname de la URL o `router.url`) es el detalle público de una raid. */
export function isPublicRaidPath(path: string): boolean {
  return PUBLIC_RAID_PATH_PATTERN.test(path);
}
