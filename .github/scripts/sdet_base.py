"""
Módulo base compartido por los 4 scripts SDET.

Responsabilidades:
- Lectura del diff
- Lectura del contexto del proyecto
- Lectura del contexto del PR
- Llamadas a IA con fallback:
    Gemini -> DeepSeek -> OpenAI
- Escritura de resultados
"""

import os
import sys
import requests

MAX_DIFF_CHARS = 20000

# ---------------------------------------------------------
# API Keys
# ---------------------------------------------------------

GEMINI_API_KEY = os.environ.get("GEMINI_API_KEY", "")
DEEPSEEK_API_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
OPENAI_API_KEY = os.environ.get("OPENAI_API_KEY", "")

# ---------------------------------------------------------
# Lectura de archivos
# ---------------------------------------------------------

def read_diff(path: str = "pr_diff.diff") -> str:
    try:
        with open(path, "r", encoding="utf-8") as f:
            content = f.read().strip()

        if not content:
            return "[DIFF VACÍO — no se detectaron cambios]"

        if len(content) > MAX_DIFF_CHARS:
            content = (
                    content[:MAX_DIFF_CHARS]
                    + "\n\n[... diff truncado por tamaño ...]"
            )

        return content

    except FileNotFoundError:
        return "[DIFF NO DISPONIBLE — archivo pr_diff.diff no encontrado]"


def read_project_context(path: str = "TEAMS_FC_CONTEXT.md") -> str:
    try:
        with open(path, "r", encoding="utf-8") as f:
            return f"\n\n## Contexto del proyecto\n{f.read().strip()}\n"

    except FileNotFoundError:
        return ""


def get_pr_context() -> dict:
    return {
        "title": os.environ.get("PR_TITLE", "(sin título)"),
        "body": os.environ.get("PR_BODY", "(sin descripción)"),
        "base_ref": os.environ.get("BASE_REF", "(rama base desconocida)"),
        "pr_number": os.environ.get("PR_NUMBER", "?"),
    }

# ---------------------------------------------------------
# Gemini
# ---------------------------------------------------------

def call_gemini(prompt_text: str):
    if not GEMINI_API_KEY:
        return None, "GEMINI_API_KEY no configurada"

    url = (
        "https://generativelanguage.googleapis.com/v1beta/models/"
        f"gemini-2.0-flash:generateContent?key={GEMINI_API_KEY}"
    )

    payload = {
        "contents": [
            {
                "parts": [
                    {
                        "text": prompt_text
                    }
                ]
            }
        ],
        "generationConfig": {
            "temperature": 0.2,
            "maxOutputTokens": 3000
        }
    }

    try:
        response = requests.post(
            url,
            json=payload,
            timeout=60
        )

        if response.status_code == 200:
            data = response.json()

            try:
                text = (
                    data["candidates"][0]
                    ["content"]["parts"][0]["text"]
                )

                return text.strip(), None

            except (KeyError, IndexError):
                return None, "Gemini respuesta inesperada"

        if response.status_code == 429:
            return None, "quota_exceeded"

        return (
            None,
            f"Gemini error {response.status_code}: {response.text[:300]}"
        )

    except Exception as e:
        return None, f"Gemini exception: {e}"

# ---------------------------------------------------------
# DeepSeek
# ---------------------------------------------------------

def call_deepseek(prompt_text: str):
    if not DEEPSEEK_API_KEY:
        return None, "DEEPSEEK_API_KEY no configurada"

    headers = {
        "Authorization": f"Bearer {DEEPSEEK_API_KEY}",
        "Content-Type": "application/json"
    }

    payload = {
        "model": "deepseek-chat",
        "messages": [
            {
                "role": "user",
                "content": prompt_text
            }
        ],
        "temperature": 0.2,
        "max_tokens": 3000
    }

    try:
        response = requests.post(
            "https://api.deepseek.com/v1/chat/completions",
            headers=headers,
            json=payload,
            timeout=60
        )

        if response.status_code == 200:
            data = response.json()

            return (
                data["choices"][0]["message"]["content"].strip(),
                None
            )

        if (
                response.status_code == 402
                or "insufficient_quota" in response.text.lower()
        ):
            return None, "quota_exceeded"

        return (
            None,
            f"DeepSeek error {response.status_code}: {response.text[:300]}"
        )

    except Exception as e:
        return None, f"DeepSeek exception: {e}"

# ---------------------------------------------------------
# OpenAI
# ---------------------------------------------------------

def call_openai_provider(prompt_text: str, model: str = "gpt-5.5"):
    if not OPENAI_API_KEY:
        return None, "OPENAI_API_KEY no configurada"

    try:
        from openai import OpenAI

        client = OpenAI(api_key=OPENAI_API_KEY)

        if hasattr(client, "responses"):

            response = client.responses.create(
                model=model,
                input=prompt_text
            )

            return response.output_text.strip(), None

        response = client.chat.completions.create(
            model=model,
            messages=[
                {
                    "role": "user",
                    "content": prompt_text
                }
            ],
            temperature=0.2,
            max_tokens=3000
        )

        return (
            response.choices[0].message.content.strip(),
            None
        )

    except Exception as e:
        msg = str(e)

        if (
                "insufficient_quota" in msg.lower()
                or "429" in msg
        ):
            return None, "quota_exceeded"

        return None, f"OpenAI error: {msg}"

# ---------------------------------------------------------
# Fallback
# ---------------------------------------------------------

def _fallback_message(reason: str, skill_name: str) -> str:
    return f"""
## ⚠️ {skill_name} — No disponible

**Motivo:** {reason}

**Impacto:** El análisis no pudo generarse.

**Acción sugerida:**
- Verificar GEMINI_API_KEY
- Verificar DEEPSEEK_API_KEY
- Verificar OPENAI_API_KEY
- Revisar cuotas y facturación
- Reejecutar el workflow
"""


def call_ai_with_fallback(
        prompt_text: str,
        skill_name: str
) -> str:

    # -----------------------------------------------------
    # 1. Gemini
    # -----------------------------------------------------

    if GEMINI_API_KEY:

        result, error = call_gemini(prompt_text)

        if result:
            print("✅ Análisis generado con Gemini")
            return result

        print(f"⚠️ Gemini: {error}")

    # -----------------------------------------------------
    # 2. DeepSeek
    # -----------------------------------------------------

    if DEEPSEEK_API_KEY:

        result, error = call_deepseek(prompt_text)

        if result:
            print("✅ Análisis generado con DeepSeek")
            return result

        print(f"⚠️ DeepSeek: {error}")

    # -----------------------------------------------------
    # 3. OpenAI
    # -----------------------------------------------------

    if OPENAI_API_KEY:

        result, error = call_openai_provider(prompt_text)

        if result:
            print("✅ Análisis generado con OpenAI")
            return result

        print(f"⚠️ OpenAI: {error}")

    # -----------------------------------------------------
    # Ninguno disponible
    # -----------------------------------------------------

    return _fallback_message(
        "Ningún proveedor pudo responder.",
        skill_name
    )

# ---------------------------------------------------------
# API pública utilizada por los reviewers
# ---------------------------------------------------------

def call_ai(
        prompt_text: str,
        skill_name: str
) -> str:
    return call_ai_with_fallback(
        prompt_text,
        skill_name
    )

# ---------------------------------------------------------
# Escritura de salida
# ---------------------------------------------------------

def write_output(content: str, path: str):
    try:
        with open(path, "w", encoding="utf-8") as f:
            f.write(content)

        print(f"✅ Output guardado en: {path}")

    except Exception as e:
        print(
            f"❌ Error escribiendo {path}: {e}",
            file=sys.stderr
        )