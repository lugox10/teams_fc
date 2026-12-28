import { expect, type Page } from '@playwright/test';

export class LoginPage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async goto(): Promise<void> {
    await this.page.goto('/web/login');
  }

  async login(username: string, password: string): Promise<void> {
    await this.page.locator('input[name="username"]').fill(username);
    await this.page.locator('input[name="password"]').fill(password);
    await this.page
      .getByRole('button', { name: /Iniciar Sesi[oó]n/i })
      .click();
  }

  async expectAdminPanelLoaded(): Promise<void> {
    await expect(this.page).toHaveURL(/\/web\/adminHome\/admin\/panel/);
    await expect(
      this.page.getByRole('heading', {
        name: /Panel de Administración/i,
        level: 1,
      }),
    ).toBeVisible();
  }

  async expectLoginError(): Promise<void> {
    await expect(this.page).toHaveURL(/[?&]error(?:=|&|$)/);
    await expect(this.page.locator('.alert.alert-danger')).toBeVisible();
  }
}
