import AxeBuilder from "@axe-core/playwright";
import { test, expect } from "@playwright/test";

/**
 * Accesibilidad automatizada con axe (change frontend-review-followups): las
 * páginas principales no reportan violaciones de impacto `serious` o
 * `critical`; las de impacto `minor`/`moderate` se reportan como advertencia
 * en la salida del test pero no lo hacen fallar (spec `e2e-testing`).
 *
 * El escaneo corre sobre las páginas ya cargadas y con los datos de prueba
 * presentes (el seed de gimnasios y las raids creadas por la propia suite).
 */

const PAGES = [
  { name: "la lista de gimnasios", path: "/" },
  { name: "la lista de raids", path: "/raids" },
  { name: "el formulario de gimnasio", path: "/nuevo" },
];

for (const { name, path } of PAGES) {
  test(`la página ${name} no reporta violaciones graves de accesibilidad`, async ({
    page,
  }) => {
    await page.goto(path);
    // Espera a que termine la carga inicial: el spinner del estado de carga
    // desaparece cuando llegan los datos (en el formulario no hay list-state
    // y la espera resuelve de inmediato).
    await page
      .locator("app-list-state mat-spinner")
      .waitFor({ state: "detached", timeout: 20_000 });

    const results = await new AxeBuilder({ page }).analyze();

    const severe = results.violations.filter(
      (violation) => violation.impact === "serious" || violation.impact === "critical",
    );
    const minor = results.violations.filter(
      (violation) => violation.impact === "minor" || violation.impact === "moderate",
    );
    for (const violation of minor) {
      // Se reportan pero no bloquean: quedan como advertencia en la salida.
      console.warn(`[a11y] ${name}: ${violation.id} (${violation.impact}) — ${violation.help}`);
      test.info().annotations.push({
        type: "a11y",
        description: `${violation.id} (${violation.impact}): ${violation.help}`,
      });
    }

    const details = severe
      .map(
        (violation) =>
          `  ${violation.id} (${violation.impact}): ${violation.help} → ` +
          violation.nodes.map((node) => node.target.join(" ")).join(", "),
      )
      .join("\n");
    expect(severe, `Violaciones graves de accesibilidad en ${name}:\n${details}`).toEqual([]);
  });
}