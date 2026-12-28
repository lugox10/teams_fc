# E2E — Playwright

## Prerrequisitos
- Node.js 22 recomendado (es la versión usada en GitHub Actions) y npm.
- Aplicación accesible en `http://localhost:8080` (por ejemplo, con `docker compose up -d`, sin apuntar a producción).
- Opcional: `k6` no es necesario para los tests E2E.

```bash
cd e2e
npm ci
```

`e2e/.env` es opcional; si existe, `BASE_URL` puede definir otra URL. Sin archivo se usa `http://localhost:8080`. Los tests crean sus propios datos únicos y no necesitan usuarios fijos ni credenciales productivas.

## Comandos

| Comando | Uso |
|---|---|
| `npm run test:smoke` | Ejecuta los 3 smokes `@smoke`; es lo que corre el PR gate. |
| `npm test` | Ejecuta todos los specs bajo `specs/`; hoy incluye los smokes y, cuando existan, los `@regression`. |
| `npm run test:headed` | Igual que `npm test`, mostrando navegador. |
| `npm run report` | Abre el reporte HTML de la última corrida. |

Para ejecutar un archivo o un test puntual: `npx playwright test specs/smoke/admin-league-register.spec.ts` (agregar `--grep "texto"` si hace falta). No usar `waitForTimeout`; preferir assertions web-first (`toBeVisible`, `toHaveURL`, `toHaveText`).

## Reportes y fallos
- **HTML:** `e2e/playwright-report/index.html`; abrir con `npm run report` o el archivo.
- **JUnit:** `e2e/test-results/junit.xml`.
- **Evidencia de fallo:** screenshots en `test-results`, videos y trazas con `retain-on-failure` (configuración del proyecto). En CI se suben como artifact `playwright-artifacts` por 7 días.
- Ejecución local con 1 worker y `retries: 0`; en CI hay 2 reintentos y `forbidOnly`.
- Si falla en CI, descargar el artifact, abrir el HTML y revisar `test-results/<test>/error-context.md`, screenshot y video antes de cambiar selectores.

## Agregar un test o Page Object
1. Generar datos con `generateAdminData()` y/o `generatePlayerData()` de `e2e/utils/data-factory.ts`; no escribir usernames, emails, ligas ni contraseñas fijas.
2. Crear o ampliar un Page Object en `e2e/pages/` con métodos de acción y aserciones de negocio. Preferir `input[name="..."]`/`select[name="..."]` para campos y `getByRole` para botones, links y headings.
3. Crear el spec en `e2e/specs/smoke/` con tag `@smoke` si es crítico para PR, o en `e2e/specs/regression/` con `@regression` si es negativo/nightly. El nombre del test debe incluir el tag.
4. Iniciar sesión explícitamente cuando el flujo lo requiera; no asumir auto-login tras registro de player.
5. Verificar URL + heading/elemento de tabla; no aseverar el toast efímero. Evitar `waitForTimeout`, sleeps y selectores por texto largo.
6. Ejecutar `npm test` localmente y revisar el reporte antes de abrir PR. Si un test falla, documentar si es bug de la app o del test; no silenciarlo con `skip`/`fixme` sin justificación.

## Qué no commitear
`.env`, `e2e/.env`, `e2e/.env.*` (salvo `.env.example`), `e2e/node_modules/`, `e2e/playwright-report/`, `e2e/test-results/` y `e2e/fixtures/auth-states/`. El `.gitignore` raíz ya cubre estos patrones; verificar con `git status` antes de commitear.

## CI y artefactos
- Workflow `E2E + K6 Smoke`: se dispara con PRs hacia `lugotfcx` y `workflow_dispatch`; corre `e2e-smoke` y `k6-smoke` en paralelo. En el job E2E ejecuta `npm ci`, instala Chromium con dependencias y corre `npm run test:smoke` contra `http://localhost:8080`.
- El artifact `playwright-artifacts` contiene `e2e/playwright-report/` y `e2e/test-results/`.
- El nightly `K6 Nightly Load` no ejecuta Playwright; su detalle está en `performance/README.md`.
