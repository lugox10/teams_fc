import os
from openai import OpenAI

api_key = os.environ["OPENAI_API_KEY"]
pr_title = os.environ.get("PR_TITLE", "")
pr_body = os.environ.get("PR_BODY", "")

with open("pr_diff.diff", "r") as f:
    diff = f.read()

# Lee contexto del proyecto si existe
context = ""
try:
    with open("TEAMS_FC_CONTEXT.md", "r") as f:
        context = f"\n\n## Contexto del proyecto\n{f.read()}\n"
except:
    pass

prompt = f"""
Actúa como un SDET senior especializado en calidad no funcional, con énfasis fuerte en seguridad, arquitectura, mantenibilidad, observabilidad y resiliencia.

Pull Request: {pr_title}
Descripción: {pr_body}
{context}
Diff del código:
{diff}

Debes evaluar: autenticación, autorización, exposición de datos, inyección, subida de archivos, integraciones, manejo de errores, observabilidad, resiliencia, compatibilidad operativa.

Responde EXACTAMENTE en este formato:

### 📋 Resumen del cambio
[1-2 líneas]

### ⚠️ Supuestos asumidos
[Lista, marcando [INCIERTO] si falta info]

### ✅ Cumplimiento no funcional
SÍ / PARCIAL / NO — [justificación breve]

### 🔴 Hallazgos críticos
- **[CRÍTICO]** ...
  - *Área*: seguridad / arquitectura / resiliencia / observabilidad
  - *Prueba sugerida*: ...

### 🟡 Hallazgos importantes
- **[IMPORTANTE]** ...

### 🔵 Mejoras y observaciones
- **[MEJORA]** ...

### 🔐 Observaciones de seguridad
- **[SEGURIDAD]** Riesgo...
  - *Impacto*: ...
  - *Recomendación*: ...
  - *Aprendizaje*: ...

### 🛠️ Observaciones de calidad estática
- **[SONAR]** ...
- **[HUSKY]** ...

### 🧪 Cobertura de pruebas de seguridad y resiliencia faltante
[Tipo, Escenario, Prioridad]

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
with open("review_output_security.txt", "w") as f:
    f.write(review)
print(review)