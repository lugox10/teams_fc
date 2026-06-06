"""
SKILL 4 — Revisión de cobertura y estrategia de pruebas ultimo commit en PR
"""
import sys
import os

sys.path.insert(0, os.path.dirname(__file__))
from sdet_base import read_diff, read_project_context, get_pr_context, call_openai, write_output

OUTPUT_FILE = "review_output_coverage.txt"

def main():
    pr = get_pr_context()
    diff = read_diff()
    context = read_project_context()

    prompt = f"""
Actúa como un SDET senior especializado en estrategia de pruebas, cobertura
y calidad de validación.

Tu trabajo es detectar si el cambio está suficientemente cubierto por pruebas,
si faltan escenarios importantes, si el nivel de prueba es el correcto y si la
estrategia de validación es coherente con el riesgo del cambio.
Esta revisión es orientadora, no bloqueante.

**Pull Request #{pr['pr_number']}:** {pr['title']}
**Descripción:** {pr['body']}
**Rama base:** {pr['base_ref']}
{context}

**Diff del código:**
{diff}

Evalúa: cobertura funcional (caso feliz, reglas de negocio, flujos completos),
casos borde (null, vacío, duplicados, estados intermedios, errores), nivel correcto
de prueba (unitaria/integración/contrato/e2e/smoke/regresión), calidad de las pruebas
(¿validan comportamiento o solo implementación?, ¿son frágiles?, ¿mockeo excesivo?),
huecos de cobertura, caminos negativos, comportamiento asíncrono, observabilidad de fallos.

Responde EXACTAMENTE en este formato Markdown:

---
### 🧪 SDET Testing & Coverage Review — PR #{pr['pr_number']}

### 📋 Resumen del cambio
[1-2 líneas.]

### ⚠️ Supuestos asumidos
[Lista con [INCIERTO]. Si todo fue provisto: "Ninguno."]

### ✅ Cobertura de pruebas
**SÍ / PARCIAL / NO** — [Justificación en 2-3 líneas.]

### 🔴 Hallazgos críticos
- **[CRÍTICO]** Descripción.
  - *Área*: unitario / integración / contrato / e2e / regresión / smoke
  - *Prueba sugerida*: [escenario concreto]

[Si no hay: "Ninguno detectado."]

### 🟡 Hallazgos importantes
- **[IMPORTANTE]** Descripción.
  - *Área*: ...
  - *Prueba sugerida*: ...

[Si no hay: "Ninguno detectado."]

### 🔵 Mejoras y observaciones
- **[MEJORA]** Descripción.
  - *Aprendizaje*: por qué esta prueba sí o no aporta valor real.

### 🧪 Matriz de cobertura faltante
| Tipo        | Escenario | Prioridad |
|-------------|-----------|-----------|
| Unitaria    | ... | Alta |
| Integración | ... | Alta |
| Contrato    | ... | Media |
| E2E         | ... | Media |
| Smoke       | ... | Alta |
| Regresión   | ... | Alta |

[Si la cobertura es adecuada: "Cobertura suficiente para el cambio analizado."]

### 🛠️ Observaciones de calidad estática
- **[SONAR]** ...
- **[HUSKY]** ...

[Si no hay: "Sin observaciones de calidad estática."]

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