import os
import openai
from openai import OpenAI

# Leer las variables de entorno que pusimos en el workflow
api_key = os.environ["OPENAI_API_KEY"]
pr_title = os.environ.get("PR_TITLE", "")
pr_body = os.environ.get("PR_BODY", "")

# Leer el diff que generamos
with open("pr_diff.diff", "r") as f:
    diff = f.read()

# Construir el prompt para la IA
prompt = f"""
Eres un SDET senior especializado en validación funcional de cambios de código.

Pull Request: {pr_title}
Descripción: {pr_body}

Diff del código:
{diff}

Debes evaluar: reglas de negocio, casos borde, regresiones, contratos, integridad de datos, dependencias externas.

Responde EXACTAMENTE en este formato:

## Hallazgos Críticos (severidad alta)
- Problema: ... - Impacto: ... - Recomendación: ...

## Hallazgos de Mejora (severidad media/baja)
- Problema: ... - Recomendación: ...

## Veredicto Final
Estado: APROBADO | APROBADO CON OBSERVACIONES | REQUIERE CORRECCIÓN
Riesgo de negocio: ...
Pruebas sugeridas: ...
"""

# Llamar a OpenAI
client = OpenAI(api_key=api_key)
response = client.chat.completions.create(
    model="gpt-3.5-turbo",  # o "gpt-4" si tienes acceso
    messages=[{"role": "user", "content": prompt}],
    temperature=0.2
)

review_text = response.choices[0].message.content

# Guardar la revisión en un archivo para luego comentarlo en el PR
with open("review_output.txt", "w") as f:
    f.write(review_text)

# Mostrar también en la consola (para verlo en los logs de GitHub)
print(review_text)