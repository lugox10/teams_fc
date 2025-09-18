function fn() {
  var config = {};

  // URL base de tu backend
  config.baseUrl = 'http://localhost:8080';

  // No mantener cookies entre requests (estado limpio)
  karate.configure('cookies', null);

  // Headers por defecto
  config.headers = { 'Content-Type': 'application/json' };

  // Hacer login como ADMIN solo una vez por ejecución de test y guardar token
  // El login.feature debe devolver una variable 'token' con el JWT
  var single = karate.callSingle('classpath:com/lugo/teams_fc/karate/admin/login.feature');
  if (single && single.token) {
    config.authToken = 'Bearer ' + single.token;
    // header listo para usar en tests de admin
    config.adminHeaders = { Authorization: config.authToken, 'Content-Type': 'application/json' };
    karate.log('>> admin token set');
  } else {
    karate.log('!! no se obtuvo token admin desde login.feature');
  }

  return config;
}
