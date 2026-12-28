import { expect, type Page } from '@playwright/test';

export class MiLigaPage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async goto(): Promise<void> {
    await this.page.goto('/web/league/mi-liga');
  }

  async expectLeagueVisible(name: string): Promise<void> {
    await expect(this.page).toHaveURL(/\/web\/league\/mi-liga/);
    await expect(
      this.page.getByRole('heading', { name, level: 2 }),
    ).toBeVisible();
  }

  async expectMemberCount(count: number): Promise<void> {
    // La tabla de miembros de mi-liga.html está comentada en el template;
    // el jugador solo ve el resumen "Miembros actuales: N".
    const memberCount = this.page
      .locator('p')
      .filter({ hasText: 'Miembros actuales' })
      .locator('span');

    await expect(memberCount).toHaveText(String(count));
  }
}
