import { expect, type Page } from '@playwright/test';
import type { PlayerData } from '../utils/data-factory';

export class PlayerRegisterPage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async expectLoaded(): Promise<void> {
    await expect(this.page).toHaveURL(/\/web\/auth\/registro/);
    await expect(
      this.page.getByRole('heading', {
        name: /Registrate en Teams FC/i,
        level: 4,
      }),
    ).toBeVisible();
  }

  async fillForm(data: PlayerData): Promise<void> {
    await this.page.locator('input[name="name"]').fill(data.name);
    await this.page.locator('input[name="lastName"]').fill(data.lastName);
    await this.page.locator('input[name="userName"]').fill(data.userName);
    await this.page.locator('input[name="email"]').fill(data.email);
    // El input de password no tiene label asociado; name=password es estable.
    await this.page.locator('input[name="password"]').fill(data.password);
    await this.page
      .locator('select[name="playingPosition"]')
      .selectOption(data.playingPosition);
    await this.page.locator('input[name="edad"]').fill(String(data.edad));
    // Mismo criterio que en el registro admin: el name del checkbox es estable.
    await this.page.locator('input[name="termsAccepted"]').check();
  }

  async submit(): Promise<void> {
    await this.page.getByRole('button', { name: /Crear cuenta/i }).click();
  }
}
