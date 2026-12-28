import { expect, test } from '@playwright/test';
import { generateAdminData } from '../../utils/data-factory';
import { AdminRegisterPage } from '../../pages/AdminRegisterPage';
import { HomePage } from '../../pages/HomePage';
import { LoginPage } from '../../pages/LoginPage';

test('admin register + login → panel admin @smoke', async ({ page }) => {
  const data = generateAdminData();
  const home = new HomePage(page);
  const register = new AdminRegisterPage(page);
  const login = new LoginPage(page);

  // 1. Home carga
  await home.goto();
  await home.expectLoaded();

  // 2. Ir a registro
  await home.clickCrearLiga();
  await register.fillForm(data);
  await register.submit();

  // 3. Verificar redirect a /web/home + heading "Bienvenido a Teams FC"
  await expect(page).toHaveURL(/\/web\/home/);
  await expect(
    page.getByRole('heading', { name: /Bienvenido a Teams FC/i }),
  ).toBeVisible();

  // 4. Login (NO hay auto-login)
  await login.goto();
  await login.login(data.userName, data.password);

  // 5. Verificar panel admin
  await login.expectAdminPanelLoaded();
});
