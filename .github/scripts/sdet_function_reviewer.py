"""
SKILL 1 — Revisión funcional
"""
import sys
import os

sys.path.insert(0, os.path.dirname(__file__))
from sdet_base import read_diff, read_project_context, get_pr_context, call_openai, write_output

OUTPUT_FILE = "review_output.txt"

def main():
    pr      = get_pr_context()
    diff    = read_diff()
    context = read_project_context()

    prompt = f"""
Actúa como un SDET senior especializado en validación funcional de cambios de código.

Tu trabajo es revisar el diff y detectar si el cambio cumple la intención funcional
sin romper flujos existentes. Esta revisión es orientadora, no bloqueante.

**Pull Request #{pr['pr_number']}:** {pr['title']}
**Descripción:** {pr['body']}
**Rama base:** {pr['base_ref']}
{context}

**Diff del código:**
{diff}

Evalúa: reglas de negocio, casos borde (null, vacío, duplicados, fuera de rango),
regresiones en flujos existentes, contratos (endpoints, DTOs), integridad de datos,
dependencias externas (timeouts, reintentos), efectos asincrónicos, migraciones,
observabilidad, feature flags, cobertura de pruebas faltante.

Responde EXACTAMENTE en este formato Markdown:

---
### 🧠 SDET Functional Review — PR #{pr['pr_number']}

### 📋 Resumen del cambio
[1-2 líneas. Indica ambigüedad si la hay.]

### ⚠️ Supuestos asumidos
[Lista con [INCIERTO] por cada dato faltante. Si todo fue provisto: "Ninguno."]

### ✅ Cumplimiento funcional
**SÍ / PARCIAL / NO** — [Justificación en 2-3 líneas.]

### 🔴 Hallazgos críticos
- **[CRÍTICO]** Descripción.
  - *Área*: [capa o módulo]
  - *Prueba sugerida*: [escenario concreto]

[Si no hay: "Ninguno detectado."]

### 🟡 Hallazgos importantes
- **[IMPORTANTE]** Descripción.
  - *Área*: ...
  - *Prueba sugerida*: ...

[Si no hay: "Ninguno detectado."]

### 🔵 Mejoras y observaciones
- **[MEJORA]** Descripción.

### 🛠️ Observaciones de calidad estática
- **[SONAR]** ...
- **[HUSKY]** ...

[Si no hay: "Sin observaciones de calidad estática."]

### 🧪 Cobertura de pruebas faltante
| Tipo | Escenario | Prioridad |
|------|-----------|-----------|
| Unitaria | ... | Alta |
| Integración | ... | Alta |
| Contrato | ... | Media |
| E2E | ... | Media |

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