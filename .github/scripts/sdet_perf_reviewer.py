"""
SKILL 3 — Revisión de rendimiento y escalabilidad
"""
import sys
import os

sys.path.insert(0, os.path.dirname(__file__))
from sdet_base import read_diff, read_project_context, get_pr_context, call_openai, write_output

OUTPUT_FILE = "review_output_perf.txt"

def main():
    pr      = get_pr_context()
    diff    = read_diff()
    context = read_project_context()

    prompt = f"""
Actúa como un SDET senior especializado en performance, escalabilidad, eficiencia
y consumo de recursos.

Tu trabajo es detectar si el cambio puede introducir degradaciones de rendimiento,
problemas de escalabilidad, consumo excesivo de recursos o cuellos de botella.
Esta revisión es orientadora, no bloqueante.

**Pull Request #{pr['pr_number']}:** {pr['title']}
**Descripción:** {pr['body']}
**Rama base:** {pr['base_ref']}
{context}

**Diff del código:**
{diff}

Evalúa: base de datos (N+1, consultas en loops, falta de índices, findAll sin paginación,
eager loading excesivo), backend (O(n²), bucles anidados, memoria sin límite, serialización
repetitiva), frontend (renderizados innecesarios, llamadas repetidas, lazy loading),
integraciones (timeout, retries, caché), escalabilidad (10x, 100x, 1000x de volumen),
observabilidad de rendimiento.

Responde EXACTAMENTE en este formato Markdown:

---
### ⚡ SDET Performance Review — PR #{pr['pr_number']}

### 📋 Resumen del cambio
[1-2 líneas.]

### ⚠️ Supuestos asumidos
[Lista con [INCIERTO] si falta volumen, stack o métricas. Si todo fue provisto: "Ninguno."]

### ✅ Cumplimiento de rendimiento
**SÍ / PARCIAL / NO** — [Justificación breve.]

### 🔴 Hallazgos críticos
- **[CRÍTICO]** Descripción.
  - *Área*: BD / Backend / Frontend / Integración / Escalabilidad
  - *Impacto esperado*: qué ocurrirá bajo carga.
  - *Prueba sugerida*: [escenario concreto]

[Si no hay: "Ninguno detectado."]

### 🟡 Hallazgos importantes
- **[IMPORTANTE]** Descripción.
  - *Área*: ...
  - *Impacto esperado*: ...
  - *Prueba sugerida*: ...

[Si no hay: "Ninguno detectado."]

### 🔵 Mejoras y observaciones
- **[MEJORA]** Descripción.
  - *Aprendizaje*: explicación breve para junior/middle.

### 📈 Riesgos de escalabilidad
| Escenario   | Evaluación |
|-------------|------------|
| 10x carga   | [resultado esperado o INCIERTO] |
| 100x carga  | [resultado esperado o INCIERTO] |
| 1000x carga | [resultado esperado o INCIERTO] |

### 🛠️ Observaciones de calidad estática
- **[SONAR]** ...
- **[HUSKY]** ...

[Si no hay: "Sin observaciones de calidad estática."]

### 🧪 Cobertura de pruebas de rendimiento faltante
| Tipo        | Escenario | Prioridad |
|-------------|-----------|-----------|
| Performance | ... | Alta |
| Stress      | ... | Alta |
| Spike       | ... | Alta |
| Soak        | ... | Media |
| Integración | ... | Media |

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