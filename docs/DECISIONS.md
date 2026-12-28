# Decisiones de calidad — Teams FC

Documento vivo de las decisiones técnicas del proyecto de calidad. Última revisión: 2026-12-28. Si una decisión cambia, actualizar este archivo en el mismo PR.

## 1. Stack de calidad
- **E2E:** Playwright 1.66.1 con TypeScript (`e2e/`), Chromium y Page Objects. Reporter HTML, JUnit y lista; `trace`/`video` con `retain-on-failure` y screenshot `only-on-failure`.
- **Carga:** K6 2.2.0; smoke de PR y load nightly sobre `GET /health`.
- **CI:** GitHub Actions `ubuntu-24.04`, Node 22 y Java 17 Temurin. Workflows `E2E + K6 Smoke` (PR gate) y `K6 Nightly Load`.
- **CD:** Jenkinsfile con stages Build JAR, Build Docker Image, E2E Smoke aislado y Deploy to Production.
- No se usan Cypress, Selenium, BDD, Screenplay, Allure ni Grafana para esta suite; el reporter nativo de Playwright y los artifacts cubren el tamaño actual del equipo.

## 2. Arquitectura E2E y datos
- **POM + fixtures nativos:** `e2e/pages/` encapsula acciones y `e2e/specs/` contiene los tests. No hay capa BDD para no añadir traducción innecesaria.
- **Data factory:** `e2e/utils/data-factory.ts` expone `generateRunId()`, `generateAdminData()` y `generatePlayerData()`.
- `generateRunId()` genera 6 caracteres: los 2 últimos del timestamp en base36 más 4 caracteres aleatorios. El timestamp base36 completo ocupa ~8 caracteres y no cabía en el límite de 6.
- **Por qué datos únicos por test:** la BD es compartida, no hay endpoint para borrar ligas y existen constraints únicos en `players.username`, `players.email`, `leagues.name` y `user_leagues(player_id)`. Cada test crea su propio admin+liga (y su player si lo necesita) mediante UI, sin `beforeAll` compartido ni orden obligatorio.
- **Límites de datos:** `userName` admin ASCII de 3–20; `userName` player de 3–20; `name`/`lastName` solo letras de 3–15; contraseña admin ≥4 y player ≥6; edad 18–80; `telefono` de 7–15 dígitos. El DTO/HTML de liga permiten hasta 50 caracteres, pero la entidad `League.name` limita a 20: generar nombres reales de ≤20.
- **Normalización del player:** el controller guarda `userName` en mayúsculas y `email` en minúsculas. Los Page Objects de tablas comparan texto de forma case-insensitive.
- **Sin credenciales hardcodeadas:** los tests no leen usuarios fijos ni `.env` de producción; `BASE_URL` se pasa por entorno y por defecto es `http://localhost:8080`.
- **Cleanup:** no existe borrado de ligas; en local los datos se acumulan y en CI se usan runners/volúmenes efímeros. No aseverar conteos absolutos ni IDs.

## 3. Selectores, aserciones y flujos
- Campos de formulario con `input[name="..."]`/`select[name="..."]` porque toleran cambios de label, id o placeholder. Botones, links y headings con `getByRole`.
- Se verifican **URL + heading/elemento de tabla** en lugar del toast de 5 segundos. El toast puede cambiar o desaparecer antes de la aserción.
- **Registro admin+liga:** un solo formulario `POST /web/league/registro-league`; éxito redirige a `/web/home`; no hay auto-login. Login explícito posterior.
- **Registro player:** `POST /web/auth/registro` con `ligaId`; el controller intenta autenticar y devuelve `redirect:/web/player/home`, pero sin persistencia de contexto la sesión no queda válida y el navegador termina en `/`. Los tests no asumen auto-login: hacen login explícito.
- **Home player:** heading `⚙ Krack, {name}` (usa `name`, no `userName`).
- **Miembros:** `/web/league/mi-liga` muestra el nombre de la liga y «Miembros actuales: N», pero la tabla de miembros está comentada en la plantilla; la fila y el rol (`Miembro`/`Administrador`) se verifican en `/web/league/admin/gestion`.

## 4. Estrategia de ejecución
- **Smoke (PR):** 3 tests `@smoke` en `e2e/specs/smoke/`: alta admin+liga, alta player+membership y cross-check admin/player. Es el gate rápido de cada PR junto con K6 smoke.
- **Regresión/nightly:** los negativos y casos borde irán en `e2e/specs/regression/` con `@regression` y no bloquearán PRs; el nightly actual ejecuta K6 load, no E2E. La carpeta de regresión aún no está implementada.
- **Criterio:** lo corto bloquea (smoke), lo largo informa (carga/regresión). Ante fallo de un test, no silenciarlo: registrar el hallazgo y corregir el test o la app.

## 5. CI/CD e aislamiento
- **GitHub Actions `E2E + K6 Smoke`:** `pull_request` a `lugotfcx` + `workflow_dispatch`; jobs `e2e-smoke` y `k6-smoke` en paralelo, `ubuntu-24.04`. Concurrency por `github.ref` cancela ejecuciones anteriores del mismo ref.
- Los 10 secrets de aplicación (`MYSQL_ROOT_PASSWORD`, `JWT_SECRET`, `APP_BASE_URL`, `EPAYCO_PUBLIC_KEY`, `EPAYCO_PRIVATE_KEY`, `EPAYCO_API_URL`, `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`) se escriben en el `.env` del runner; nunca se versionan.
- **K6 Nightly Load:** cron `0 2 * * *` UTC + `workflow_dispatch`; 20 VUs durante 5 min; thresholds `p95 < 1000 ms`, `p99 < 2000 ms`, fallos < 1%; artifact `k6-summary-load` por 30 días. Concurrency `k6-nightly` con `cancel-in-progress: false`.
- **Jenkins E2E Smoke:** corre entre Build Docker Image y Deploy to Production y usa la imagen recién construida (`APP_IMAGE_TAG=${DOCKER_TAG}`).
  - Aislamiento por `BUILD_TAG`: contenedores `teamsfc-e2e-*-<sufijo>` y red bridge propia; no usa `teamsfc-app`, `teamsfc-db`, volúmenes ni el `/opt/teams_fc` de producción.
  - La app solo publica un puerto loopback efímero (`127.0.0.1::8080`) para que el agente espere `/health`; Playwright corre en la red interna y usa DNS de contenedor.
  - MariaDB recibe solo `MYSQL_ROOT_PASSWORD` (env-file temporal de una línea, modo 077) y `MYSQL_DATABASE=teams_fc2`; la app recibe el entorno completo desde `/opt/teams_fc/.env` o variables de Jenkins. El temporal se borra en el `finally`.
  - Playwright tiene timeout de 10 min; se valida que el puerto obtenido por `docker port` no esté vacío; en fallo se imprimen logs tail 100 de app y DB y se relanza el error; el `finally` elimina contenedores, red y temporal. Si E2E falla, Deploy to Production no corre.

## 6. Hallazgos abiertos de la app y seguridad
- **Búsqueda pública:** `buscar-ligas.js` hace `fetch` a `/teams-fc/web/league/api/search?...`, context path que no coincide con el despliegue raíz; además la búsqueda solo resalta tarjetas ya renderizadas, no filtra. Los smokes pueden seguir porque buscan la tarjeta por heading y abren «Registro y Detalles», pero la función está rota para el usuario.
- **Visibilidad:** una liga recién creada como `PUBLIC` apareció en `mi-liga` con la etiqueta «Privada». No bloquea la suite actual; revisar mapeo/plantilla.
- **Autorización:** `AdminPanelController` no tiene `@PreAuthorize` en `GET /web/adminHome/admin/public/encuentros/entre-fechas` ni en `GET /web/adminHome/admin/public/encuentro/detalle/{id}`. `WebSecurityConfig` restringe `/web/admin/**` con `ADMIN`, pero no `/web/adminHome/**`; revisar si deben ser públicos o requerir rol.
- **Credenciales en desarrollo:** `src/main/resources/application-dev.properties` está trackeado y contiene credenciales literales (Gmail app password y JWT dev). No copiar esos valores en logs/tests; rotarlas, sacarlas del repo y moverlas a variables de entorno/secretos. Su historial de Git también debe revisarse.
- **Line endings:** el fix de `entrypoint.sh` a LF y `.gitattributes` (`*.sh text eol=lf`, `/gradlew text eol=lf`) evita fallos de shebang/CRLF en Linux y Jenkins. El `entrypoint.sh` actual aún conserva una línea residual `RUN sed ...` después del `exec` y el texto del `echo` aparece con mojibake; limpiar en un PR de aplicación.
- **Tabla comentada:** la tabla de miembros de `mi-liga.html` está dentro de un comentario HTML; si se reactiva, actualizar los Page Objects y los tests de miembro.

## 7. Límites actuales
- No hay cleanup de ligas por API ni UI; cada corrida local deja datos nuevos y puede crecer la BD. Usar `runId` único y runners efímeros en CI.
- El runner compartido de GitHub Actions hace que las métricas de K6 sean orientativas, no una medición de producción.
- `entrypoint.sh` y las credenciales de desarrollo son deuda técnica; cualquier cambio de app va en un PR separado, no en el de documentación.
