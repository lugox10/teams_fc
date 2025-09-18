Feature: Flow ADMIN -> crear match y ver encuentro actual

  Background:
    * url baseUrl
    # usamos el token obtenido en karate-config.js y expuesto como authToken/adminHeaders
    * header Authorization = authToken
    * header Content-Type = 'application/json'

  Scenario: Crear un match como ADMIN
    Given path '/matches/admin'
    And request
    """
    {
      "fecha": "2025-10-01T18:00:00",
      "jornada": "Jornada 1",
      "ubicacion": "Cancha Central",
      "horaInicio": "2025-10-01T18:00:00",
      "fotoCancha": null,
      "rutaFotoCancha": "ruta/foto.png",
      "tipoDeCancha": "5x5",
      "duracion": 90,
      "clima": "Soleado",
      "estado": { "hash": 0 },
      "golesEquipoA": 0,
      "golesEquipoB": 0,
      "observaciones": "Partido de prueba",
      "equipoA": { "nombre": "Team A", "observacionesTeam": "N/A" },
      "equipoB": { "nombre": "Team B", "observacionesTeam": "N/A" }
    }
    """
    When method post
    Then status 201
    And match response.equipoA.nombre == 'Team A'
    * def createdMatchId = response.id
    * print 'Created match id:', createdMatchId

  Scenario: Ver encuentro actual (GET)
    Given path '/matches/verEncuentroActual'
    When method get
    Then status 200
    # Validamos algunos campos claves que deberían venir
    And match response contains { ubicacion: '#notnull', equipoA: '#notnull' }
