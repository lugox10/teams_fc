import { expect, type Page } from '@playwright/test';

export class HomePage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async goto(): Promise<void> {
    await this.page.goto('/');
  }

  async expectLoaded(): Promise<void> {
    await expect(
      this.page.getByRole('heading', { name: /TEAMS FÚTBOL CLUB/i, level: 1 }),
    ).toBeVisible();
  }

  async clickCrearLiga(): Promise<void> {
    await this.page.getByRole('link', { name: /Crear liga/i }).click();
  }

  async clickLogin(): Promise<void> {
    await this.page
      .locator('nav.navbar')
      .getByRole('link', { name: /Iniciar Sesi[oó]n/i })
      .click();
  }

  async searchLeague(name: string): Promise<void> {
    // La sección arranca colapsada (fifa-effects.js); hay que expandirla antes.
    const toggle = this.page.locator('#toggleLeaguesBtn');
    if ((await toggle.getAttribute('aria-expanded')) !== 'true') {
      await toggle.click();
    }

    await this.page.locator('#searchInput').fill(name);
    await this.page.locator('#searchButton').click();
  }

  async openLeagueFromSearch(name: string): Promise<void> {
    const card = this.page
      .locator('#leaguesContainer .league-card-item')
      .filter({
        has: this.page.getByRole('heading', { name, level: 5 }),
      });

    await card.getByRole('link', { name: /Registro y Detalles/i }).click();
  }
}
