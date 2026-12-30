import { test } from '@playwright/test';
import { LoginPage } from '../../pages/LoginPage';
import { generateRunId } from '../../utils/data-factory';

test.describe('Login negativo', () => {
  test('login con usuario inexistente muestra error @regression', async ({ page }) => {
    const login = new LoginPage(page);
    const username = `noexiste_${generateRunId()}`;

    await login.goto();
    await login.login(username, 'Password123$');
    await login.expectLoginError();
  });

  // Nota: sin un usuario semilla ambos tests ejercitan el mismo rechazo
  // genérico de Spring Security. Este caso podrá cubrir "usuario existente +
  // password incorrecta" cuando se defina cómo obtener un usuario semilla.
  test('login con password incorrecta muestra error @regression', async ({ page }) => {
    const login = new LoginPage(page);
    const username = `usuario_${generateRunId()}`;

    await login.goto();
    await login.login(username, 'PasswordIncorrecta$');
    await login.expectLoginError();
  });
});
