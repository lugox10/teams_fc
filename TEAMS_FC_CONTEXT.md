# Teams FC - Contexto para revisión de código

## Reglas de negocio
- Participaciones: solo si el partido está ACTIVO.
- Pagos: integración con EPAYCO. No confirmar participación si el pago falla.
- Usuarios: no pueden participar dos veces en el mismo partido.

## Arquitectura
- Backend: Spring Boot + JPA + MariaDB.
- Autenticación: JWT.
- Frontend: (si aplica, describe)
- Integraciones: EPAYCO API, SMTP para correos.

## Contratos importantes
- POST /api/participaciones: { usuarioId, partidoId, monto }
- Respuesta de error: debe incluir código y mensaje (ver OpenAPI).

## Riesgos conocidos
- Consistencia en pagos: evitar cobro duplicado.
- Escalabilidad: consultas de partidos activos deben estar indexadas.