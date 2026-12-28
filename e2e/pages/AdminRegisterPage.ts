import type { Page } from '@playwright/test';
import type { AdminData } from '../utils/data-factory';

export class AdminRegisterPage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async goto(): Promise<void> {
    await this.page.goto('/web/league/registro-league');
  }

  async fillForm(data: AdminData): Promise<void> {
    await this.page.locator('input[name="userName"]').fill(data.userName);
    await this.page.locator('input[name="email"]').fill(data.email);
    await this.page.locator('input[name="name"]').fill(data.name);
    await this.page.locator('input[name="lastName"]').fill(data.lastName);
    await this.page.locator('input[name="password"]').fill(data.password);
    await this.page.locator('input[name="telefono"]').fill(data.telefono);
    await this.page.locator('input[name="nombreLiga"]').fill(data.nombreLiga);

    // No abrimos el modal de términos: marcamos el checkbox directamente.
    // Solo agregar closeTermsModalIfVisible() si una ejecución real demuestra
    // que el modal intercepta el envío. En el DOM actual el nombre accesible
    // del checkbox viene del title; input[name] es el selector estable.
    await this.page.locator('input[name="termsAccepted"]').check();
  }

  async submit(): Promise<void> {
    await this.page
      .getByRole('button', { name: /Crear liga de Campeones/i })
      .click();
  }
}
