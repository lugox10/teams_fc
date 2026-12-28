# Performance tests (K6)

## Smoke (local, contra Docker local)

    k6 run -e BASE_URL=http://localhost:8080 performance/smoke/health.js

## Thresholds

- `http_req_failed < 1%`
- `http_req_duration p(95) < 500ms`

Si un threshold falla, k6 devuelve exit code ≠ 0 y el pipeline debe marcarse como fallido.
