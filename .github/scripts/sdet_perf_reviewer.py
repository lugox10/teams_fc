import os
from openai import OpenAI

# Configuración
api_key = os.environ["OPENAI_API_KEY"]
pr_title = os.environ.get("PR_TITLE", "")
pr_body = os.environ.get("PR_BODY", "")

# Leer el diff generado en el workflow
with open("pr_diff.diff", "r") as f:
    diff = f.read()

# Contexto opcional del proyecto
context = ""
try:
    with open("TEAMS_FC_CONTEXT.md", "r") as f:
        context = f"\n\n## Contexto del proyecto (Teams FC)\n{f.read()}\n"
except FileNotFoundError:
    pass

# Prompt completo de la skill de rendimiento (versión refinada que tú definiste)
prompt = f"""
Actúa como un SDET senior especializado en performance, escalabilidad, eficiencia y consumo de recursos.

**Pull Request:** {pr_title}
**Descripción:** {pr_body}
{context}
**Diff del código:**
{diff}

Debes evaluar: base de datos (N+1, joins, índices, paginación), backend (complejidad O(n²), bucles, memoria), frontend (renderizados, llamadas repetidas), integraciones (timeouts, caché), escalabilidad (10x, 100x, 1000x), observabilidad de rendimiento.

Responde EXACTAMENTE en este formato (con las secciones y emojis indicados):

### 📋 Resumen del cambio
[1-2 líneas]

### ⚠️ Supuestos asumidos
[Lista lo que falta, marcando [INCIERTO] si no se proveyó volumen, stack o métricas]

### ✅ Cumplimiento de rendimiento
SÍ / PARCIAL / NO — [justificación breve]

### 🔴 Hallazgos críticos
- **[CRÍTICO]** Descripción.
  - *Área*: BD / Backend / Frontend / Integración / Escalabilidad
  - *Impacto esperado*: ...
  - *Prueba sugerida*: ...

### 🟡 Hallazgos importantes
- **[IMPORTANTE]** Descripción.
  - *Área*: ...
  - *Impacto esperado*: ...
  - *Prueba sugerida*: ...

### 🔵 Mejoras y observaciones
- **[MEJORA]** Descripción.
  - *Aprendizaje*: explicación breve para junior/middle

### 📈 Riesgos de escalabilidad
| Escenario   | Evaluación |
|-------------|------------|
| 10x carga   | [resultado o INCIERTO] |
| 100x carga  | [resultado o INCIERTO] |
| 1000x carga | [resultado o INCIERTO] |

### 🛠️ Observaciones de calidad estática
- **[SONAR]** ...
- **[HUSKY]** ...

### 🧪 Cobertura de pruebas de rendimiento faltante
| Tipo        | Escenario | Prioridad |
|-------------|-----------|-----------|
| Performance | ... | Alta |
| Stress      | ... | Alta |
| Spike       | ... | Alta |
| Soak        | ... | Media |

### 🏁 Veredicto final
| | |
|---|---|
| **Estado** | APROBADO / APROBADO CON OBSERVACIONES / REQUIERE REVISIÓN |
| **Razón** | ... |
| **Acción sugerida** | ... |

> 💡 Este veredicto es una recomendación. El merge lo decide el equipo.
"""

# Llamada a OpenAI
client = OpenAI(api_key=api_key)
response = client.chat.completions.create(
    model="gpt-3.5-turbo",  # o "gpt-4" si tienes acceso
    messages=[{"role": "user", "content": prompt}],
    temperature=0.2
)

review_text = response.choices[0].message.content

# Guardar en archivo para que el workflow lo publique como comentario
with open("review_output_perf.txt", "w") as f:
    f.write(review_text)

# Mostrar en logs (debug)
print(review_text)