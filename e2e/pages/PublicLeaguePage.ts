import { expect, type Page } from '@playwright/test';

export class PublicLeaguePage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async clickRegistrarme(): Promise<void> {
    await this.page
      .getByRole('link', { name: /Registrarme en esta liga/i })
      .click();
  }

  async expectLeagueName(name: string): Promise<void> {
    await expect(
      this.page.getByRole('heading', { name, level: 4 }),
    ).toBeVisible();
  }
}
