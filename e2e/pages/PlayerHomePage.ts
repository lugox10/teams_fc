import { expect, type Page } from '@playwright/test';

export class PlayerHomePage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async expectLoaded(playerName: string): Promise<void> {
    await expect(this.page).toHaveURL(/\/web\/player\/home/);
    await expect(
      this.page.getByRole('heading', {
        name: `Krack, ${playerName}`,
        level: 2,
      }),
    ).toBeVisible();
  }
}
