# 🤖 SDET AI Review System — Set de Skills QA

Sistema completo de revisión de código asistida por IA con criterio de SDET senior.
Cuatro skills complementarias que se ejecutan automáticamente en cada Pull Request.

---

## 📐 El sistema completo

```
                    SKILL 1
                  Funcional
              ¿Hace lo que debe?
                  /        \
                 /            \
         SKILL 2              SKILL 3
      Seguridad &          Performance &
      Arquitectura          Escalabilidad
    ¿Lo hace de forma     ¿Seguirá funcionando
    segura y operable?    cuando el sistema crezca?
                 \            /
                  \          /
                    SKILL 4
               Estrategia de pruebas
           ¿Cómo demostramos que funciona
            y seguirá funcionando?
```

---

## 📁 Estructura de archivos

```
tu-repositorio/
│
├── .github/
│   ├── workflows/
│   │   └── sdet-full-review.yml        ← workflow de GitHub Actions
│   │
│   └── scripts/
│       ├── sdet_base.py                ← módulo base compartido (multi-proveedor IA)
│       ├── sdet_reviewer.py            ← SKILL 1: Revisión funcional
│       ├── sdet_security_reviewer.py   ← SKILL 2: Seguridad y arquitectura
│       ├── sdet_perf_reviewer.py       ← SKILL 3: Performance y escalabilidad
│       └── sdet_coverage_reviewer.py   ← SKILL 4: Cobertura y estrategia de pruebas
│
├── skills/
│   ├── SKILL.md                        ← Skill 1: Funcional
│   ├── SKILL-nonfunctional-security.md ← Skill 2: Seguridad
│   ├── SKILL-performance.md            ← Skill 3: Performance
│   └── SKILL-testing-strategy.md       ← Skill 4: Testing
│
└── TEAMS_FC_CONTEXT.md                 ← (opcional) contexto de tu proyecto
```

---

## ⚡ Las cuatro skills

### SKILL 1 — Revisión Funcional
**Archivo**: `SKILL.md`
**Pregunta clave**: ¿El cambio hace lo que debe hacer?
**Cuándo usarla**: lógica de negocio, flujos de usuario, contratos de API, DTOs, validaciones.
**Foco**: cumplimiento funcional, casos borde, regresiones, feature flags, migraciones.
**No cubre**: seguridad profunda, arquitectura, performance, estrategia de pruebas.

---

### SKILL 2 — Revisión No Funcional y Seguridad
**Archivo**: `SKILL-nonfunctional-security.md`
**Pregunta clave**: ¿Lo hace de forma segura, mantenible y operable?
**Cuándo usarla**: autenticación, autorización, exposición de datos, integraciones externas.
**Foco**: seguridad (authn/authz/inyección/exposición), arquitectura, resiliencia, observabilidad.
**No cubre**: lógica de negocio, performance, estrategia de pruebas.

---

### SKILL 3 — Revisión de Rendimiento y Escalabilidad
**Archivo**: `SKILL-performance.md`
**Pregunta clave**: ¿Seguirá funcionando cuando el sistema crezca?
**Cuándo usarla**: consultas a BD, procesamiento de datos, rutas críticas de tráfico.
**Foco**: N+1, complejidad algorítmica, escalabilidad 10x/100x/1000x, caché.
**No cubre**: lógica de negocio, seguridad, estrategia de pruebas.

---

### SKILL 4 — Revisión de Estrategia y Cobertura de Pruebas
**Archivo**: `SKILL-testing-strategy.md`
**Pregunta clave**: ¿Cómo demostramos que funciona y seguirá funcionando?
**Cuándo usarla**: siempre — es la skill de cierre del set.
**Foco**: cobertura funcional, calidad de pruebas, nivel correcto, huecos, regresión.
**No cubre**: análisis funcional, seguridad ni performance directamente.

---

## 🚀 Guía de instalación paso a paso

### Paso 1 — Crea las carpetas en tu repositorio

Desde la raíz de tu repositorio, crea esta estructura:

```bash
mkdir -p .github/workflows
mkdir -p .github/scripts
mkdir -p skills
```

---

### Paso 2 — Copia los archivos

Copia cada archivo en su ubicación correspondiente:

| Archivo fuente              | Destino en tu repo                              |
|-----------------------------|--------------------------------------------------|
| `sdet-full-review.yml`      | `.github/workflows/sdet-full-review.yml`         |
| `sdet_base.py`              | `.github/scripts/sdet_base.py`                   |
| `sdet_reviewer.py`          | `.github/scripts/sdet_reviewer.py`               |
| `sdet_security_reviewer.py` | `.github/scripts/sdet_security_reviewer.py`      |
| `sdet_perf_reviewer.py`     | `.github/scripts/sdet_perf_reviewer.py`          |
| `sdet_coverage_reviewer.py` | `.github/scripts/sdet_coverage_reviewer.py`      |
---

### Paso 3 — Elige y configura tu proveedor de IA

El sistema soporta 4 proveedores con fallback automático.
Si el primero falla o tiene cuota agotada, prueba el siguiente automáticamente.

#### Orden de prioridad:

```
1. Gemini 2.0 Flash   → GEMINI_API_KEY    (gratuito, 1500 req/día)
2. Groq Llama 3.3 70b → GROQ_API_KEY     (gratuito, 14400 req/día)
3. DeepSeek Chat      → DEEPSEEK_API_KEY  (~$0.001 por review)
4. OpenAI gpt-4o      → OPENAI_API_KEY    (pago, máxima calidad)
```

**Recomendación**: configura Gemini + Groq como primarios gratuitos.
Con 1 PR por día estás muy por debajo de los límites.

---

#### Cómo obtener cada API key:

**Gemini (recomendado — gratis):**
1. Ve a [aistudio.google.com](https://aistudio.google.com)
2. Inicia sesión con tu cuenta de Google
3. Haz clic en **Get API key** → **Create API key**
4. Copia la key (empieza con `AIza...`)

**Groq (recomendado — gratis):**
1. Ve a [console.groq.com](https://console.groq.com)
2. Crea una cuenta gratuita
3. Ve a **API Keys** → **Create API Key**
4. Copia la key (empieza con `gsk_...`)

**DeepSeek (casi gratis):**
1. Ve a [platform.deepseek.com](https://platform.deepseek.com)
2. Crea una cuenta
3. Ve a **API Keys** → **Create new key**
4. Carga $1-2 de crédito (dura meses con este uso)
5. Copia la key (empieza con `sk-...`)

**OpenAI (pago):**
1. Ve a [platform.openai.com](https://platform.openai.com)
2. Ve a **API keys** → **Create new secret key**
3. Activa billing en **Settings → Billing**
4. Copia la key (empieza con `sk-...`)

---

### Paso 4 — Agrega las keys como secrets en GitHub

1. Ve a tu repositorio en GitHub
2. Haz clic en **Settings** (pestaña superior)
3. En el menú izquierdo: **Secrets and variables** → **Actions**
4. Haz clic en **New repository secret**
5. Agrega cada key con su nombre exacto:

| Name | Value |
|------|-------|
| `GEMINI_API_KEY` | tu key de Google AI Studio |
| `GROQ_API_KEY` | tu key de Groq |
| `DEEPSEEK_API_KEY` | tu key de DeepSeek (opcional) |
| `OPENAI_API_KEY` | tu key de OpenAI (opcional) |

> ⚠️ Los nombres deben ser exactamente iguales — respetan mayúsculas.
> Con configurar solo `GEMINI_API_KEY` + `GROQ_API_KEY` es suficiente para empezar.

---

### Paso 5 — Contexto del proyecto (opcional pero recomendado)

Crea un archivo `TEAMS_FC_CONTEXT.md` en la raíz de tu repositorio.
Los scripts lo leen automáticamente para dar contexto a la IA.

Ejemplo de contenido:

```markdown
# Contexto del proyecto — Teams FC
breve ejemplo de contexto para que la IA entienda mejor el dominio y reglas de negocio.
Cuanto más específico, mejor — especialmente en reglas de negocio y arquitectura.

## Stack tecnológico
- Backend: Java 17 + Spring Boot 3 + Spring Security
- Base de datos: PostgreSQL con Hibernate/JPA
- Frontend: Thymeleaf + Bootstrap 5
- Autenticación: JWT + Spring Security
- Testing: JUnit 5 + Mockito
- CI/CD: GitHub Actions

## Arquitectura
- Patrón: MVC con capas Service/Repository
- Módulos principales: auth, leagues, players, matches, convocatorias

## Reglas de negocio clave
- Un jugador solo puede pertenecer a una liga
- Solo el ADMIN de la liga puede convocar jugadores
- Las convocatorias expiran en 24 horas

## Convenciones de código
- Controladores en infrastructure/thymeleaf
- Servicios en application/service
- Entidades en domain/model
```

---

### Paso 6 — Verifica la instalación

Crea un Pull Request de prueba con cualquier cambio pequeño.
Deberías ver en la pestaña **Checks** del PR:

```
✅ 🧠 SDET Functional Reviewer
✅ 🔐 SDET Security Reviewer
✅ ⚡ SDET Performance Reviewer
✅ 🧪 SDET Testing & Coverage Reviewer
```

Cada job publica un comentario en el PR con el análisis correspondiente.

---

## 🔄 Combinaciones recomendadas por tipo de cambio

| Tipo de cambio                          | Skills que se ejecutan |
|-----------------------------------------|------------------------|
| Nuevo endpoint con lógica de negocio    | 1 + 2 + 4              |
| Nuevo endpoint con consultas a BD       | 1 + 2 + 3 + 4          |
| Refactor interno sin cambio de contrato | 2 + 3 + 4              |
| Nuevo formulario o flujo de usuario     | 1 + 4                  |
| Cambio de autenticación o permisos      | 2 + 4                  |
| Migración de datos                      | 1 + 2 + 4              |
| Integración con servicio externo        | 2 + 3 + 4              |
| Corrección de bug en regla de negocio   | 1 + 4                  |
| Nueva consulta o reporte con muchos datos | 3 + 4                |
| Proceso batch o job programado          | 3 + 4                  |
| Breaking change en contrato de API      | 1 + 2 + 4              |
| Subida de archivos                      | 2 + 4                  |
| Nueva pantalla o componente frontend    | 1 + 3 + 4              |

> El workflow ejecuta las 4 siempre en paralelo para no añadir tiempo al PR.

---

## 🛡️ Principios del sistema

1. **No bloqueante** — ninguna skill bloquea merges automáticamente.
   El veredicto es siempre una recomendación para el equipo.

2. **Sin solapamiento** — cada skill tiene foco distinto.
   Usadas juntas no duplican análisis, se complementan.

3. **Educativo** — los hallazgos incluyen `Aprendizaje` para que juniors
   y middles entiendan el riesgo y no lo repitan.

4. **Resiliente** — si un proveedor falla o tiene cuota agotada,
   el sistema prueba el siguiente automáticamente sin romper el job.

5. **Compatible con CI** — SonarQube y Husky solo aparecen como
   observaciones informativas, nunca como criterio de bloqueo.

6. **Límite de diff** — si el diff supera 500 líneas, las skills
   recomiendan dividirlo por módulo para mantener precisión.

---

## ❓ Solución de problemas frecuentes

### `exit code 1` — el script falla
**Causa más común**: la API key no está configurada o tiene cuota agotada.
**Solución**: verifica en Settings → Secrets → Actions que el nombre del secret
es exactamente igual al que espera el script.

### `File 'review_output.txt' does not exist`
**Causa**: el script anterior falló y no generó el archivo de output.
**Solución**: revisa los logs del step anterior para ver el error real.

### `Error code: 429 — insufficient_quota`
**Causa**: cuota agotada en OpenAI.
**Solución**: recarga créditos en platform.openai.com/account/billing
o configura `GEMINI_API_KEY` / `GROQ_API_KEY` como alternativa gratuita.

### Los 4 jobs fallan al mismo tiempo
**Causa más probable**: ninguna API key está configurada como secret.
**Solución**: agrega al menos `GEMINI_API_KEY` en Settings → Secrets → Actions.

### Warning: `Node.js 20 is deprecated`
**No es un error** — es una advertencia. El workflow ya incluye
`FORCE_JAVASCRIPT_ACTIONS_TO_NODE24: true` para silenciarlo.

---

## 📊 Entradas que mejoran la calidad del análisis

| Entrada | Dónde configurarla | Impacto |
|---------|--------------------|---------|
| Stack tecnológico | `TEAMS_FC_CONTEXT.md` | Alto — recomendaciones específicas |
| Reglas de negocio | `TEAMS_FC_CONTEXT.md` | Alto — detecta regresiones reales |
| Título descriptivo del PR | Al crear el PR | Medio — mejor contexto |
| Descripción del PR | Al crear el PR | Alto — entiende la intención |
| Rama base correcta | Configuración del PR | Medio — análisis de regresión |

---

## 🗓️ Skills pendientes por construir

| Skill | Propósito |
|-------|-----------|
| QA Playwright formal | Revisión y generación de pruebas e2e con Page Objects |
| QA Contratos de eventos | Esquemas Avro/JSON, compatibilidad Kafka/RabbitMQ |
| QA Accesibilidad | WCAG, ARIA, navegación por teclado |
| QA Mobile | Performance y UX en dispositivos móviles |
| QA Documento maestro | Las 4 skills unificadas con scoring y orden formal |

---

## 📄 Licencia

Este sistema de skills SDET fue diseñado por Andres lugo empleado de ias Software para uso interno del equipo de desarrollo.
Las skills son orientadoras — las decisiones de merge las toma siempre el equipo.