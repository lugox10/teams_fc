import { expect, test } from '@playwright/test';
import { generateAdminData, generatePlayerData } from '../../utils/data-factory';
import { AdminMembersPage } from '../../pages/AdminMembersPage';
import { AdminRegisterPage } from '../../pages/AdminRegisterPage';
import { HomePage } from '../../pages/HomePage';
import { LoginPage } from '../../pages/LoginPage';
import { MiLigaPage } from '../../pages/MiLigaPage';
import { PlayerHomePage } from '../../pages/PlayerHomePage';
import { PlayerRegisterPage } from '../../pages/PlayerRegisterPage';
import { PublicLeaguePage } from '../../pages/PublicLeaguePage';

test('admin sees player + player sees league @smoke', async ({ page }) => {
  const admin = generateAdminData();
  const player = generatePlayerData();
  const home = new HomePage(page);
  const adminRegister = new AdminRegisterPage(page);
  const login = new LoginPage(page);
  const publicLeague = new PublicLeaguePage(page);
  const playerRegister = new PlayerRegisterPage(page);
  const adminMembers = new AdminMembersPage(page);
  const playerHome = new PlayerHomePage(page);
  const miLiga = new MiLigaPage(page);

  // Administrador + liga (fixture de este test, sin login)
  await home.goto();
  await home.expectLoaded();
  await home.clickCrearLiga();
  await adminRegister.fillForm(admin);
  await adminRegister.submit();
  await expect(page).toHaveURL(/\/web\/home/);
  await expect(
    page.getByRole('heading', { name: /Bienvenido a Teams FC/i }),
  ).toBeVisible();

  // Liga pública → registro de player con ligaId
  await home.goto();
  await home.expectLoaded();
  await home.searchLeague(admin.nombreLiga);
  await home.openLeagueFromSearch(admin.nombreLiga);
  await expect(page).toHaveURL(/\/web\/leagues\/public\/\d+/);
  await publicLeague.expectLeagueName(admin.nombreLiga);
  await publicLeague.clickRegistrarme();
  await expect(page).toHaveURL(/\/web\/auth\/registro\?.*ligaId=\d+/);
  await playerRegister.expectLoaded();
  await playerRegister.fillForm(player);
  await playerRegister.submit();
  await expect(page).toHaveURL('/');
  await home.expectLoaded();

  // El admin ve al player en la gestión de miembros de su liga
  await login.goto();
  await login.login(admin.userName, admin.password);
  await login.expectAdminPanelLoaded();
  await adminMembers.goto();
  await expect(page).toHaveURL(/\/web\/league\/admin\/gestion/);
  await adminMembers.expectMemberVisible(player.userName, player.email);
  await adminMembers.expectRole(player.userName, 'Miembro');

  // Logout y verificación desde el lado del player
  await page.getByRole('button', { name: /Salir/i }).click();
  await expect(page).toHaveURL('/');
  await home.expectLoaded();
  await login.goto();
  await login.login(player.userName, player.password);
  await playerHome.expectLoaded(player.name);

  await miLiga.goto();
  await miLiga.expectLeagueVisible(admin.nombreLiga);
  await miLiga.expectMemberCount(2);
});
