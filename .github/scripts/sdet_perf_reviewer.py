"""
SKILL 3 — Revisión de performance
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
Actúa como un SDET senior especializado en performance y escalabilidad.

Tu trabajo es revisar el diff e identificar posibles cuellos de botella, ineficiencias
o degradaciones de rendimiento. Esta revisión es orientadora, no bloqueante.

**Pull Request #{pr['pr_number']}:** {pr['title']}
**Descripción:** {pr['body']}
**Rama base:** {pr['base_ref']}
{context}

**Diff del código:**
{diff}

Evalúa: algoritmos y estructuras de datos (complejidad temporal/espacial), uso de caché,
consultas a BD (n+1, índices, lazy loading), procesamiento asíncrono, concurrencia,
bloqueos, uso de recursos (memoria, hilos, conexiones), latencia en llamadas externas,
rendimiento en carga, tamaño de payloads, compresión, paginación.

Responde EXACTAMENTE en este formato Markdown:

---
### ⚡ SDET Performance Review — PR #{pr['pr_number']}

### 📋 Resumen del cambio
[1-2 líneas. Identifica puntos críticos de rendimiento.]

### ⚠️ Supuestos asumidos
[Lista con [INCIERTO] si falta perfil de carga o métricas. Si todo claro: "Ninguno."]

### ✅ Impacto en rendimiento
**BAJO / MEDIO / ALTO / CRÍTICO** — [Justificación breve.]

### 🔴 Hallazgos críticos
- **[CRÍTICO]** Descripción.
  - *Componente*: ...
  - *Prueba sugerida*: [métrica, herramienta o escenario de carga]

[Si no hay: "Ninguno detectado."]

### 🟡 Hallazgos importantes
- **[IMPORTANTE]** Descripción.
  - *Componente*: ...
  - *Optimización sugerida*: ...

[Si no hay: "Ninguno detectado."]

### 🔵 Mejoras y observaciones
- **[MEJORA]** Descripción (ej. añadir índices, paginación, caché).

### 🛠️ Observaciones de calidad estática
- **[SONAR]** ...
- **[HUSKY]** ...

### 🧪 Pruebas de rendimiento sugeridas
| Tipo | Escenario | Métrica objetivo |
|------|-----------|------------------|
| Carga | ... | TPS / latencia p95 |
| Estrés | ... | Punto de quiebre |
| Spike | ... | Recuperación |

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