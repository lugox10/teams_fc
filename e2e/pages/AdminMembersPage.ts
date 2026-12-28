import { expect, type Page } from '@playwright/test';

export class AdminMembersPage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async goto(): Promise<void> {
    await this.page.goto('/web/league/admin/gestion');
  }

  async expectMemberVisible(userName: string, email: string): Promise<void> {
    const row = this.memberRow(userName).filter({ hasText: email });

    await expect(row).toBeVisible();
  }

  async expectRole(
    userName: string,
    role: 'Miembro' | 'Administrador',
  ): Promise<void> {
    const row = this.memberRow(userName);

    await expect(row).toBeVisible();
    await expect(row.locator('.badge')).toHaveText(role);
  }

  private memberRow(userName: string) {
    // userName se normaliza a mayúsculas en el registro del player.
    return this.page
      .locator('table tbody tr')
      .filter({ hasText: userName });
  }
}
