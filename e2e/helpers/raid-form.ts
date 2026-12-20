import { expect } from "@playwright/test";
import type { Page } from "@playwright/test";

import { raidTimeHHMM } from "./raid-time";

export interface RaidFormOptions {
  /** Término de búsqueda del jefe (nombre en el snapshot, minúsculas). Default "snorlax". */
  pokemon?: string;
  /** Descripción del nivel (p. ej. "Nivel 5"). Default "Nivel 5". */
  level?: string;
  /** Texto del color del gym (Amarillo/Azul/Rojo/Blanco). Default "Amarillo". */
  gymColor?: string;
  /** Hora HH:MM del formulario. Default ahora+10min (ver raid-time). */
  time?: string;
  /** Ronda (1-6). Default "1". */
  round?: string;
  /** Cantidad de confirmados (1-20). Default "1". */
  confirmed?: string;
}

const DEFAULTS = {
  pokemon: "snorlax",
  level: "Nivel 5",
  gymColor: "Amarillo",
  round: "1",
  confirmed: "1",
} as const;

/**
 * Llena el formulario de raid (`/formato`) dejándolo válido: jefe (autocomplete
 * de pokemon sobre el snapshot empaquetado, hermético), nivel, color del gym,
 * ronda, hora y confirmados. Con esto se habilitan "Generar formato" y
 * "Publicar raid".
 *
 * Los selectores se apoyan en las etiquetas (`mat-label`) y roles existentes, sin
 * `data-testid` (design D7 del change add-e2e-testing).
 */
export async function fillRaidForm(page: Page, opts: RaidFormOptions = {}): Promise<void> {
  const pokemon = opts.pokemon ?? DEFAULTS.pokemon;
  const level = opts.level ?? DEFAULTS.level;
  const gymColor = opts.gymColor ?? DEFAULTS.gymColor;
  const time = opts.time ?? raidTimeHHMM();

  // Jefe: autocomplete de pokemon. El catálogo lo sirve el snapshot empaquetado,
  // así que la búsqueda es determinista aunque el refresh de PokeAPI esté off.
  await page.locator("#pokemon-search").fill(pokemon);
  const bossOption = page.locator("mat-option", { hasText: pokemon }).first();
  await bossOption.waitFor({ state: "visible", timeout: 10_000 });
  await bossOption.click();

  await selectMatOption(page, "Nivel", level);
  await selectMatOption(page, "Color del gimnasio", gymColor);

  await fillField(page, "Ronda", opts.round ?? DEFAULTS.round);
  // Único input[type=time] del formulario.
  await page.locator('input[type="time"]').fill(time);
  await fillField(page, "Cantidad confirmados", opts.confirmed ?? DEFAULTS.confirmed);
}

/** Abre el mat-select identificado por su etiqueta y elige la opción por texto. */
async function selectMatOption(page: Page, label: string, optionText: string): Promise<void> {
  const field = page
    .locator("mat-form-field", { has: page.locator(`mat-label:has-text("${label}")`) });
  // El mat-label flotante (campo vacío) cubre el CENTRO del mat-select: clickear el centro
  // haría que el hit-target check de Playwright apunte al <label> (no descendiente del
  // mat-select) y el click quedaría esperando actionability para siempre. Se clickea el
  // lado derecho (flecha desplegable), libre del label.
  const selectEl = field.locator("mat-select");
  await selectEl.waitFor({ state: "visible", timeout: 5_000 });
  const box = await selectEl.boundingBox();
  await selectEl.click({
    position: { x: box ? box.width - 12 : 50, y: box ? box.height / 2 : 20 },
  });
  const option = page.locator("mat-option", { hasText: optionText }).first();
  await option.waitFor({ state: "visible", timeout: 5_000 });
  await option.click();
  // Espera a que el panel se desmonte (opción removida del DOM) antes de continuar.
  // Si el overlay/backdrop del panel persiste, cubre el siguiente mat-select y su
  // click queda esperando actionability (hang). El .catch evita fallar si ya
  // desapareció antes del poll.
  await option.waitFor({ state: "detached", timeout: 5_000 }).catch(() => {});
  // Confirma la selección: el trigger del select pasa a mostrar el valor.
  await expect(field).toContainText(optionText, { timeout: 5_000 });
}

/** Rellena el input numérico del mat-form-field identificado por su etiqueta. */
async function fillField(page: Page, label: string, value: string): Promise<void> {
  await page
    .locator("mat-form-field", { has: page.locator(`mat-label:has-text("${label}")`) })
    .locator("input")
    .fill(value);
}