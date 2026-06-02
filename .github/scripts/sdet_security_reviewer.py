"""
SKILL 2 — Revisión no funcional y seguridad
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
Actúa como un SDET senior especializado en calidad no funcional, con énfasis fuerte
en seguridad, arquitectura, mantenibilidad, observabilidad y resiliencia.

Tu trabajo es revisar el diff para detectar riesgos de seguridad, fragilidad
arquitectónica, problemas de escalabilidad, fallos de monitoreo o deuda técnica
que afecte la operación. Esta revisión es orientadora, no bloqueante.

**Pull Request #{pr['pr_number']}:** {pr['title']}
**Descripción:** {pr['body']}
**Rama base:** {pr['base_ref']}
{context}

**Diff del código:**
{diff}

Evalúa: autenticación y autorización (JWT, roles, ownership, elevación de privilegios),
exposición de datos (PII, tokens, secretos en logs), validación de entrada (SQL injection,
XSS, path traversal, mass assignment), arquitectura y capas, manejo de errores seguros,
observabilidad, resiliencia (timeouts, retries, circuit breakers), compatibilidad operativa,
efectos asincrónicos, cumplimiento y cifrado.

Responde EXACTAMENTE en este formato Markdown:

---
### 🔐 SDET Security Review — PR #{pr['pr_number']}

### 📋 Resumen del cambio
[1-2 líneas.]

### ⚠️ Supuestos asumidos
[Lista con [INCIERTO]. Si todo fue provisto: "Ninguno."]

### ✅ Cumplimiento no funcional
**SÍ / PARCIAL / NO** — [Justificación en 2-3 líneas.]

### 🔴 Hallazgos críticos
- **[CRÍTICO]** Descripción.
  - *Área*: seguridad / arquitectura / resiliencia / observabilidad
  - *Prueba sugerida*: [escenario concreto]

[Si no hay: "Ninguno detectado."]

### 🟡 Hallazgos importantes
- **[IMPORTANTE]** Descripción.
  - *Área*: ...
  - *Prueba sugerida*: ...

[Si no hay: "Ninguno detectado."]

### 🔵 Mejoras y observaciones
- **[MEJORA]** Descripción.

### 🔐 Observaciones de seguridad
- **[SEGURIDAD]** Riesgo detectado.
  - *Impacto*: qué puede pasar si no se corrige.
  - *Recomendación*: qué debería ajustarse.
  - *Aprendizaje*: explicación breve para junior/middle.

[Si no hay: "Sin observaciones de seguridad adicionales."]

### 🛠️ Observaciones de calidad estática
- **[SONAR]** ...
- **[HUSKY]** ...

[Si no hay: "Sin observaciones de calidad estática."]

### 🧪 Cobertura de pruebas de seguridad faltante
| Tipo | Escenario | Prioridad |
|------|-----------|-----------|
| Seguridad | ... | Alta |
| Integración | ... | Alta |
| Contrato | ... | Media |
| Performance | ... | Media |

[Si la cobertura es adecuada: "Cobertura suficiente para el cambio analizado."]

### 🏁 Veredicto final
| | |
|---|---|
| **Estado** | APROBADO / APROBADO CON OBSERVACIONES / REQUIERE REVISIÓN |
| **Razón** | [1 línea] |
| **Acción sugerida** | [Qué debería hacer el desarrollador] |

> 💡 Este veredicto es una recomendación. El merge lo decide el equipo.
---
"""
    result = call_openai(prompt)
    write_output(result, OUTPUT_FILE)

if __name__ == "__main__":
    main()