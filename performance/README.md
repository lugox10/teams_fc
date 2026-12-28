# Performance tests (K6)

Los scripts usan K6 2.2.0 y atacan `GET /health`, que debe responder `200` con body `OK`. La app de destino se pasa con `-e BASE_URL=...`; por defecto es `http://localhost:8080`.

## Ejecución local

Con la app levantada en local (nunca contra producción):

```bash
# Smoke: 5 VUs durante 30 s
k6 run -e BASE_URL=http://localhost:8080 performance/smoke/health.js

# Load: 20 VUs durante 5 min
k6 run -e BASE_URL=http://localhost:8080 performance/load/health-load.js
```

Ambos scripts expresan sus thresholds en `options`; si un threshold falla, K6 termina con código distinto de cero (99).

## Smoke vs load

| | Smoke (PR) | Load (nightly) |
|---|---|---|
| Script | `performance/smoke/health.js` | `performance/load/health-load.js` |
| Carga | 5 VUs, 30 s | 20 VUs, 5 min |
| Thresholds | `http_req_failed < 1%`, `p(95) < 500 ms` | `http_req_failed < 1%`, `p(95) < 1000 ms`, `p(99) < 2000 ms` |
| Workflow | `E2E + K6 Smoke` (PR + manual) | `K6 Nightly Load` (cron + manual) |
| Artifact | `k6-smoke-summary` / `k6-summary.json`, 7 días | `k6-summary-load` / `k6-summary-load.json`, 30 días |

El smoke es un gate rápido; el load nightly es informativo y busca degradaciones sostenidas. No reemplaza una prueba de capacidad productiva.

## Workflows

- **`E2E + K6 Smoke`** (`.github/workflows/e2e-smoke.yml`): corre en cada PR hacia `lugotfcx` y por `workflow_dispatch`. Ejecuta `e2e-smoke` (Playwright) y `k6-smoke` en paralelo. Ambos jobs construyen la app, levantan MariaDB y la app con el `.env` generado desde los 10 secrets de GitHub, esperan `/health` y usan `ubuntu-24.04`.
- **`K6 Nightly Load`** (`.github/workflows/k6-nightly.yml`): cron `0 2 * * *` (02:00 UTC) y `workflow_dispatch`. Job `k6-load` con timeout de 20 min; instala K6 2.2.0 con `grafana/setup-k6-action@v1`, ejecuta el script de load y sube `k6-summary-load` por 30 días. La concurrencia `k6-nightly` con `cancel-in-progress: false` evita que dos ejecuciones nightly se solapen.

Los workflows requieren los mismos 10 secrets de aplicación que usa el stack Docker: `MYSQL_ROOT_PASSWORD`, `JWT_SECRET`, `APP_BASE_URL`, `EPAYCO_PUBLIC_KEY`, `EPAYCO_PRIVATE_KEY`, `EPAYCO_API_URL`, `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`. `BASE_URL=http://localhost:8080` queda fijo en el job; no es un secret.

Para el cron y el `workflow_dispatch`, el workflow debe estar en la rama por defecto del repositorio. Si el proyecto usa `lugotfcx` como rama principal, confirmar en **Settings → General → Default branch** que esté seleccionada. El `workflow_dispatch` también aparece en **Actions → K6 Nightly Load → Run workflow** una vez el workflow está en la rama por defecto.

## Cómo interpretar los summaries

Descargar el artifact correspondiente (`k6-smoke-summary` o `k6-summary-load`) y abrir el JSON. Revisar:
- `metrics.http_req_duration.values` para `p(95)`, `p(99)` y la distribución de latencia.
- `metrics.http_req_failed.values.rate` para la tasa de fallos.
- `metrics.http_reqs.values` para cantidad/throughput.
- El estado de los thresholds en el resumen de K6 y el exit code del job.

Un fallo de threshold deja el step en rojo y, por los `if: always()`, el artifact se sube igualmente. En el workflow de PR, el fallo de K6 bloquea el gate; en nightly queda como señal informativa. Las métricas en un runner compartido de GitHub Actions son orientativas y pueden variar por la carga del host; no deben compararse como benchmark de producción.
