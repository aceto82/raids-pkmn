/**
 * Hora (HH:MM) para el campo `type="time"` del formulario de raid.
 *
 * El formulario combina este HH:MM con la fecha de hoy y lo envía en ISO-8601 con
 * offset; el backend lo valida contra su reloj en la ventana [ahora, ahora+3h]
 * (RaidService.MAX_SCHEDULE_AHEAD). Calculamos ahora+10min como margen seguro.
 *
 * Guarda de medianoche: si ahora+10min cruza medianoche, el HH:MM correspondiente
 * a mañana lo interpretaría el formulario como de hoy (quedaría en el pasado y el
 * backend lo rechazaría), así que acotamos a 23:59 de hoy.
 */
export function raidTimeHHMM(now: Date = new Date()): string {
  const target = new Date(now.getTime() + 10 * 60 * 1000);
  if (target.getDate() !== now.getDate()) {
    return "23:59";
  }
  const hh = String(target.getHours()).padStart(2, "0");
  const mm = String(target.getMinutes()).padStart(2, "0");
  return `${hh}:${mm}`;
}