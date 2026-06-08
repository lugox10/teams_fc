"""
SKILL 2 — Revisión de seguridad
"""
import sys
import os

sys.path.insert(0, os.path.dirname(__file__))
from sdet_base import read_diff, read_project_context, get_pr_context, call_openai, write_output

OUTPUT_FILE = "review_output_security.txt"

def main():
    pr      = get_pr_context()
    diff    = read_diff()
    context = read_project_context()

    prompt = f"""
Actúa como un SDET senior especializado en seguridad de aplicaciones web.

Tu trabajo es revisar el diff en busca de vulnerabilidades, malas prácticas de seguridad
y exposición de datos sensibles. Esta revisión es orientadora, no bloqueante.

**Pull Request #{pr['pr_number']}:** {pr['title']}
**Descripción:** {pr['body']}
**Rama base:** {pr['base_ref']}
{context}

**Diff del código:**
{diff}

Analiza: inyecciones (SQL, NoSQL, comandos), autenticación y autorización (roles, permisos),
manejo de sesiones, exposición de datos sensibles en logs o respuestas, validación de entrada,
CSRF, XSS, redirecciones abiertas, seguridad en APIs (cors, rate limiting, headers),
almacenamiento seguro de secretos, dependencias vulnerables, cifrado, control de acceso.

Responde EXACTAMENTE en este formato Markdown:

---
### 🔐 SDET Security Review — PR #{pr['pr_number']}

### 📋 Resumen del cambio
[1-2 líneas. Indica qué áreas sensibles se modifican.]

### ⚠️ Supuestos asumidos
[Lista con [INCIERTO] si faltan datos. Si todo fue provisto: "Ninguno."]

### ✅ Postura de seguridad
**SEGURO / RIESGO BAJO / RIESGO MEDIO / RIESGO ALTO** — [Justificación breve.]

### 🔴 Hallazgos críticos
- **[CRÍTICO]** Descripción de la vulnerabilidad.
  - *CWE*: [número si aplica]
  - *Prueba sugerida*: [cómo explotar o validar]

[Si no hay: "Ninguno detectado."]

### 🟡 Hallazgos importantes
- **[IMPORTANTE]** Descripción.
  - *Riesgo*: ...
  - *Mitigación sugerida*: ...

[Si no hay: "Ninguno detectado."]

### 🔵 Mejoras y observaciones
- **[MEJORA]** Descripción (ej. usar prepared statements, añadir rate limiting).

### 🛠️ Observaciones de calidad estática
- **[SONAR]** ...
- **[HUSKY]** ...

### 🧪 Pruebas de seguridad sugeridas
| Tipo | Escenario | Prioridad |
|------|-----------|-----------|
| SAST | ... | Alta |
| DAST | ... | Media |
| Penetración | ... | Media |

### 🏁 Veredicto final
| | |
|---|---|
| **Estado** | APROBADO / APROBADO CON OBSERVACIONES / REQUIERE REVISIÓN |
| **Razón** | [1 línea] |
| **Acción sugerida** | [Qué debe hacer el desarrollador] |

> 💡 Este veredicto es una recomendación. El merge lo decide el equipo.
---
"""
    result = call_openai(prompt)
    write_output(result, OUTPUT_FILE)

if __name__ == "__main__":
    main()