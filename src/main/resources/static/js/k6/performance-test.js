import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '10s', target: 2 },  // sube a 2 VUs en 10s
    { duration: '20s', target: 2 },  // mantén 2 VUs
    { duration: '5s', target: 0 },   // baja a 0
  ],
  thresholds: {
    http_req_duration: ['p(95)<1000'], // el 95% de peticiones < 1 segundo
    http_req_failed: ['rate<0.01'],    // menos del 1% de errores
  },
};

export default function () {
  // 1. Probar health check (público)
  let healthRes = http.get('http://localhost:8080/health');
  check(healthRes, {
    'health status 200': (r) => r.status === 200,
  });

  // 2. Probar registro de liga + administrador (simulacro)
  const uniqueId = `${__VU}_${__ITER}_${Date.now()}`;
  const payload = JSON.stringify({
    email: `test${uniqueId}@teams-fc.com`,
    password: 'Test1234',
    nombre: 'Test User',
    telefono: '123456789',
    leagueName: `Liga Test ${uniqueId}`,
    leagueDescription: 'Descripción de prueba',
    // ... otros campos según tu API
  });

  const params = {
    headers: { 'Content-Type': 'application/json' },
  };

  let regRes = http.post('http://localhost:8080/web/league/registro-league', payload, params);
  check(regRes, {
    'registro 302 redirección': (r) => r.status === 302,
  });

  sleep(1);
}