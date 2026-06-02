import os
from openai import OpenAI

api_key = os.environ["OPENAI_API_KEY"]
pr_title = os.environ.get("PR_TITLE", "")
pr_body = os.environ.get("PR_BODY", "")

with open("pr_diff.diff", "r") as f:
    diff = f.read()

context = ""
try:
    with open("TEAMS_FC_CONTEXT.md", "r") as f:
        context = f"\n\n## Contexto del proyecto\n{f.read()}\n"
except:
    pass

prompt = f"""
Actúa como un SDET senior especializado en estrategia de pruebas, cobertura y calidad de validación.

Pull Request: {pr_title}
Descripción: {pr_body}
{context}
Diff del código:
{diff}

Debes evaluar: cobertura funcional, casos borde, nivel de prueba (unitario/integración/contrato/e2e/smoke), calidad de pruebas, huecos de cobertura, regresión, validación de contratos, comportamiento de dependencias externas.

Responde EXACTAMENTE en este formato:

### 📋 Resumen del cambio
[1-2 líneas]

### ⚠️ Supuestos asumidos
[Lista con [INCIERTO]]

### ✅ Cobertura de pruebas
SÍ / PARCIAL / NO — [justificación breve]

### 🔴 Hallazgos críticos
- **[CRÍTICO]** ...
  - *Área*: unitario/integración/contrato/e2e/regresión/smoke
  - *Prueba sugerida*: ...

### 🟡 Hallazgos importantes
- **[IMPORTANTE]** ...

### 🔵 Mejoras y observaciones
- **[MEJORA]** ...
  - *Aprendizaje*: ...

### 🧪 Matriz de cobertura faltante
| Tipo | Escenario | Prioridad |
|------|-----------|-----------|
| Unitaria | ... | Alta |
| Integración | ... | Alta |
| Contrato | ... | Media |
| E2E | ... | Media |
| Smoke | ... | Alta |
| Regresión | ... | Alta |

(Si no faltan, escribe "Cobertura suficiente para el cambio analizado.")

### 🛠️ Observaciones de calidad estática
- **[SONAR]** ...
- **[HUSKY]** ...

### 🏁 Veredicto final
| | |
|---|---|
| **Estado** | APROBADO / APROBADO CON OBSERVACIONES / REQUIERE REVISIÓN |
| **Razón** | ... |
| **Acción sugerida** | ... |

> 💡 Este veredicto es una recomendación. El merge lo decide el equipo.
"""

client = OpenAI(api_key=api_key)
response = client.chat.completions.create(
    model="gpt-3.5-turbo",
    messages=[{"role": "user", "content": prompt}],
    temperature=0.2
)

review = response.choices[0].message.content
with open("review_output_coverage.txt", "w") as f:
    f.write(review)
print(review)