import type { Locator, Page } from "@playwright/test";

/**
 * Localiza la tarjeta de raid por texto visible: el nombre del jefe
 * (`.raid-boss-name`) y el nombre del gimnasio dentro de la card.
 *
 * Los tests la identificaban por el `aria-label` del contenedor
 * ('Raid de <jefe> en <gym>'); ese atributo se eliminó al dejar de ser la
 * tarjeta un elemento interactivo (change frontend-accessibility-fixes). Un
 * `aria-label` en un elemento genérico no interactivo no lo anuncian las
 * asistencias técnicas, así que no se conserva como hook de test.
 */
export function raidCard(page: Page, bossName: string, gymName: string): Locator {
  return page
    .locator(".raid-card", {
      has: page.locator(".raid-boss-name", { hasText: bossName }),
    })
    .filter({ hasText: gymName });
}
