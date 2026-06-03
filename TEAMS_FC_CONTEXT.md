# TEAMS FC CONTEXT

## 1) Visión general del sistema

Teams FC es una aplicación para organizar ligas de fútbol entre amigos o grupos cerrados.  
El sistema gestiona jugadores, ligas, encuentros, participaciones, equipos, estadísticas, ranking, mercado de jugadores y notificaciones operativas.  
La lógica está fuertemente asociada a la **liga activa** y al **encuentro activo**.

---

## 2) Reglas de dominio principales

- Un jugador pertenece a una liga o puede ser asociado a una liga después de registrarse.
- Las operaciones sensibles se validan contra la liga activa del usuario.
- Solo puede existir un encuentro `ACTUAL` por liga al mismo tiempo.
- Las participaciones se confirman, cancelan y ajustan según el encuentro activo.
- La confirmación de participación puede crear la participación si no existía.
- Las estadísticas del jugador se actualizan cuando participa, cancela o finaliza el encuentro.
- Los equipos A y B se generan y administran por encuentro.
- Las posiciones tienen cupos globales y por equipo.
- Las fotos, logos y archivos se almacenan en rutas de `uploads`.

---

## 3) Servicios principales del backend

### MatchServiceImpl
Gestiona el ciclo de vida de los encuentros: creación, actualización, activación, cancelación, cierre y finalización con estadísticas. También consulta encuentros actuales, detalles, listados por fechas y participantes confirmados.  
En la creación valida el plan o cuota disponible, evita fechas pasadas y crea automáticamente los dos equipos del encuentro.  
En actualización y cierre notifica a los jugadores confirmados.  
En finalización calcula resultados, actualiza goles, estadísticas y resultados de equipo.

### ParticipationServiceImpl
Maneja la confirmación y cancelación de asistencia, asignación automática de equipo, validación de posiciones, cupos, deudas pendientes y estado consolidado de participación.  
También expone operaciones administrativas para cambiar equipo, cambiar posición, quitar jugador y consultar disponibilidad de posiciones.  
La lógica se apoya en el encuentro activo y en la liga activa.  
Las participaciones alimentan las estadísticas del jugador y el estado de pago/asistencia.

### PlayerServiceImpl
Gestiona el registro y mantenimiento del jugador.  
Valida unicidad de username y email, protege modificación y eliminación con permisos, permite guardar foto, actualizar perfil completo, crear un admin con liga y asociar jugadores a ligas.  
También maneja búsquedas por texto y paginación por liga.  
El servicio integra almacenamiento de archivos, suscripciones, estadísticas iniciales y asociaciones con `UserLeague`.

### PlayerStatsServiceImpl
Calcula estadísticas completas del jugador por liga.  
Construye KPIs ofensivos, participación reciente, posición principal, porcentaje de asistencia, rachas, mensajes de retroalimentación y métricas de arquero.  
También expone listados y rankings derivados del historial y de las estadísticas agregadas.  
En caso de que no existan stats, retorna un DTO con valores por defecto.

### RankingServiceImpl
Construye rankings por puntaje, goles y asistencias para la liga activa o una liga específica.  
Convierte `PlayerStats` a `PlayerRankingDTO` y calcula el puntaje a partir de goles, asistencias y participaciones. :contentReference[oaicite:4]{index=4}

### PlayerMarketServiceImpl
Gestiona el perfil de mercado del jugador y la búsqueda de jugadores disponibles.  
Permite crear/actualizar un perfil propio autenticado, y filtra resultados por ciudad, departamento, país, posición, disponibilidad y tipo de partido.  
La búsqueda también soporta ordenamiento por goles, asistencias, participaciones o score de mercado.  
Usa el jugador autenticado como dueño del perfil y combina datos de `Player`, `PlayerStats` y `PlayerMarketProfile`. :contentReference[oaicite:5]{index=5}

---

## 4) Invariantes importantes del sistema

- Todo debe evaluarse dentro de la liga activa.
- Los cambios de encuentro deben respetar el estado del encuentro.
- No se debe permitir editar o cancelar fuera de las reglas de negocio.
- Las estadísticas deben quedar consistentes con participación y cancelación.
- La visibilidad de datos sensibles debe estar controlada.
- Los permisos deben validarse en backend, no solo en frontend.
- Las operaciones que afectan archivos deben considerar rutas y almacenamiento.

---

## 5) Riesgos funcionales que el sistema debe vigilar

- Duplicación de participación o reconfirmación indebida.
- Cambios de posición o equipo sin validar cupos.
- Actualización de estadísticas inconsistentes.
- Exposición de datos sensibles en DTOs o logs.
- Queries costosas por historial, rankings o listados amplios.
- Falta de control cuando no hay encuentro activo.
- Fallos silenciosos en notificaciones o integraciones externas.

---

## 6) Guía para las skills SDET

### Skill 1 — Funcional
Debe revisar reglas de negocio, flujos, regresiones, contratos y validaciones.

### Skill 2 — No funcional y seguridad
Debe revisar autenticación, autorización, exposición de datos, resiliencia, logs, arquitectura y observabilidad.

### Skill 3 — Performance
Debe revisar consultas, historial, rankings, carga, escalabilidad y costo de operaciones.

### Skill 4 — Testing
Debe revisar cobertura, huecos de validación, calidad de pruebas y niveles de prueba correctos.