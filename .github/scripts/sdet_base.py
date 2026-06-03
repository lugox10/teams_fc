import os
import sys
import requests
import json

MAX_DIFF_CHARS = 20000

# Claves API desde variables de entorno
GEMINI_API_KEY = os.environ.get("GEMINI_API_KEY", "")
DEEPSEEK_API_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
OPENAI_API_KEY = os.environ.get("OPENAI_API_KEY", "")

# ------------------------------------------------------------------
# Funciones de lectura (sin cambios)
# ------------------------------------------------------------------
def read_diff(path="pr_diff.diff"):
    try:
        with open(path, "r", encoding="utf-8") as f:
            content = f.read().strip()
        if not content:
            return "[DIFF VACÍO — no se detectaron cambios]"
        if len(content) > MAX_DIFF_CHARS:
            content = content[:MAX_DIFF_CHARS] + "\n[... truncado ...]"
        return content
    except FileNotFoundError:
        return "[DIFF NO DISPONIBLE]"

def read_project_context(path="TEAMS_FC_CONTEXT.md"):
    try:
        with open(path, "r", encoding="utf-8") as f:
            return f"\n\n## Contexto del proyecto\n{f.read().strip()}\n"
    except FileNotFoundError:
        return ""

def get_pr_context():
    return {
        "title": os.environ.get("PR_TITLE", "(sin título)"),
        "body": os.environ.get("PR_BODY", "(sin descripción)"),
        "base_ref": os.environ.get("BASE_REF", "(rama base desconocida)"),
        "pr_number": os.environ.get("PR_NUMBER", "?"),
    }

# ------------------------------------------------------------------
# Proveedores de IA
# ------------------------------------------------------------------
def call_gemini(prompt_text):
    """Llama a Gemini 2.0 Flash (gratuito)"""
    if not GEMINI_API_KEY:
        return None, "GEMINI_API_KEY no configurada"
    url = f"https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key={GEMINI_API_KEY}"
    headers = {"Content-Type": "application/json"}
    payload = {
        "contents": [{
            "parts": [{"text": prompt_text}]
        }],
        "generationConfig": {
            "temperature": 0.2,
            "maxOutputTokens": 3000,
        }
    }
    try:
        response = requests.post(url, headers=headers, json=payload, timeout=30)
        if response.status_code == 200:
            data = response.json()
            try:
                text = data["candidates"][0]["content"]["parts"][0]["text"]
                return text.strip(), None
            except (KeyError, IndexError):
                return None, "Gemini respuesta inesperada"
        elif response.status_code == 429:
            return None, "quota_exceeded"
        else:
            return None, f"Gemini error: {response.status_code} - {response.text[:200]}"
    except Exception as e:
        return None, f"Gemini exception: {str(e)}"

def call_deepseek(prompt_text):
    if not DEEPSEEK_API_KEY:
        return None, "DEEPSEEK_API_KEY no configurada"
    headers = {"Authorization": f"Bearer {DEEPSEEK_API_KEY}", "Content-Type": "application/json"}
    payload = {
        "model": "deepseek-chat",
        "messages": [{"role": "user", "content": prompt_text}],
        "temperature": 0.2,
        "max_tokens": 3000,
    }
    try:
        response = requests.post("https://api.deepseek.com/v1/chat/completions", headers=headers, json=payload, timeout=30)
        if response.status_code == 200:
            data = response.json()
            return data["choices"][0]["message"]["content"].strip(), None
        if response.status_code == 402 or "insufficient_quota" in response.text:
            return None, "quota_exceeded"
        return None, f"DeepSeek error: {response.status_code}"
    except Exception as e:
        return None, f"DeepSeek exception: {str(e)}"

def call_openai(prompt_text, model="gpt-4o"):
    try:
        from openai import OpenAI
        if not OPENAI_API_KEY:
            return None, "OPENAI_API_KEY no configurada"
        client = OpenAI(api_key=OPENAI_API_KEY)
        if hasattr(client, "responses") and hasattr(client.responses, "create"):
            response = client.responses.create(model=model, input=prompt_text)
            return response.output_text, None
        else:
            response = client.chat.completions.create(
                model=model,
                messages=[{"role": "user", "content": prompt_text}],
                temperature=0.2,
                max_tokens=3000,
            )
            return response.choices[0].message.content.strip(), None
    except Exception as e:
        msg = str(e)
        if "insufficient_quota" in msg or "429" in msg:
            return None, "quota_exceeded"
        return None, f"OpenAI error: {msg}"

def _fallback_message(reason, skill_name="SDET Review"):
    return f"""
## ⚠️ {skill_name} — No disponible

**Motivo:** {reason}

**Impacto:** El análisis no se pudo generar. El merge no está bloqueado.

**Acción sugerida:** Configurar `GEMINI_API_KEY`, `DEEPSEEK_API_KEY` o `OPENAI_API_KEY` y recargar créditos.
"""

def call_ai_with_fallback(prompt_text, skill_name="SDET Review"):
    """Prueba en orden: Gemini → DeepSeek → OpenAI"""
    # 1. Gemini (gratuito)
    if GEMINI_API_KEY:
        result, error = call_gemini(prompt_text)
        if result:
            print("✅ Análisis generado con Gemini")
            return result
        if error == "quota_exceeded":
            print("⚠️ Cuota de Gemini agotada, intentando DeepSeek...")
        else:
            print(f"❌ Error en Gemini: {error}")

    # 2. DeepSeek
    if DEEPSEEK_API_KEY:
        result, error = call_deepseek(prompt_text)
        if result:
            print("✅ Análisis generado con DeepSeek")
            return result
        if error == "quota_exceeded":
            print("⚠️ Cuota de DeepSeek agotada, intentando OpenAI...")
        else:
            print(f"❌ Error en DeepSeek: {error}")

    # 3. OpenAI
    if OPENAI_API_KEY:
        result, error = call_openai(prompt_text)
        if result:
            print("✅ Análisis generado con OpenAI")
            return result
        if error == "quota_exceeded":
            print("⚠️ Cuota de OpenAI también agotada")
        else:
            print(f"❌ Error en OpenAI: {error}")

    # Si todo falla
    return _fallback_message("No se pudo obtener análisis (ninguna API disponible o todas con cuota agotada).", skill_name)

# ------------------------------------------------------------------
# Función unificada que mantiene compatibilidad con los scripts existentes
# ------------------------------------------------------------------
def call_openai(prompt):
    """Nombre mantenido por compatibilidad, pero ahora usa el sistema multi-proveedor"""
    # Detectar skill para mensajes
    if "estrategia de pruebas" in prompt or "Testing & Coverage" in prompt:
        skill = "SDET Testing & Coverage Review"
    elif "performance" in prompt.lower() or "escalabilidad" in prompt:
        skill = "SDET Performance Review"
    elif "seguridad" in prompt or "security" in prompt.lower():
        skill = "SDET Security Review"
    else:
        skill = "SDET Functional Review"
    return call_ai_with_fallback(prompt, skill)

def write_output(content, path):
    with open(path, "w", encoding="utf-8") as f:
        f.write(content)
    print(f"✅ Output guardado en: {path}")