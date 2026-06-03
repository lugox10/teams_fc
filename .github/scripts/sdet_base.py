"""
Módulo base compartido por los 4 scripts SDET.
Maneja: lectura del diff, contexto, llamada a OpenAI con fallback a DeepSeek, escritura de output.
"""
import os
import sys
import requests

MAX_DIFF_CHARS = 20000  # aumentado un poco

# ------------------------------------------------------------------
# Configuración de API keys (desde variables de entorno)
# ------------------------------------------------------------------
OPENAI_API_KEY = os.environ.get("OPENAI_API_KEY", "")
DEEPSEEK_API_KEY = os.environ.get("DEEPSEEK_API_KEY", "")


# ------------------------------------------------------------------
# Lectura de archivos
# ------------------------------------------------------------------
def read_diff(path: str = "pr_diff.diff") -> str:
    try:
        with open(path, "r", encoding="utf-8") as f:
            content = f.read().strip()
        if not content:
            return "[DIFF VACÍO — no se detectaron cambios en archivos de código]"
        if len(content) > MAX_DIFF_CHARS:
            content = content[:MAX_DIFF_CHARS] + "\n\n[... diff truncado — supera 12000 caracteres ...]"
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
        "title":    os.environ.get("PR_TITLE",  "(sin título)"),
        "body":     os.environ.get("PR_BODY",   "(sin descripción)"),
        "base_ref": os.environ.get("BASE_REF",  "(rama base desconocida)"),
        "pr_number": os.environ.get("PR_NUMBER", "?"),
    }


# ------------------------------------------------------------------
# Llamadas a APIs con fallback
# ------------------------------------------------------------------
def _call_openai_via_chat(prompt_text: str, model: str = "gpt-4o") -> tuple[str | None, str | None]:
    """Usa la API clásica chat.completions (fallback)."""
    try:
        from openai import OpenAI
        if not OPENAI_API_KEY:
            return None, "OPENAI_API_KEY no configurada"
        client = OpenAI(api_key=OPENAI_API_KEY)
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


def _call_openai_via_responses(prompt_text: str, model: str = "gpt-4o") -> tuple[str | None, str | None]:
    """Intenta usar la nueva API responses.create (si está disponible en la versión del SDK)."""
    try:
        from openai import OpenAI
        if not OPENAI_API_KEY:
            return None, "OPENAI_API_KEY no configurada"
        client = OpenAI(api_key=OPENAI_API_KEY)
        # Verificar si el método existe
        if not hasattr(client, "responses") or not hasattr(client.responses, "create"):
            return _call_openai_via_chat(prompt_text, model)
        response = client.responses.create(
            model=model,
            input=prompt_text
        )
        return response.output_text, None
    except AttributeError:
        return _call_openai_via_chat(prompt_text, model)
    except Exception as e:
        msg = str(e)
        if "insufficient_quota" in msg or "429" in msg:
            return None, "quota_exceeded"
        return None, f"OpenAI error: {msg}"


def call_openai_primary(prompt_text: str, model: str = "gpt-4o") -> tuple[str | None, str | None]:
    """Intenta OpenAI con responses.create, fallback a chat completions."""
    return _call_openai_via_responses(prompt_text, model)


def call_deepseek(prompt_text: str) -> tuple[str | None, str | None]:
    """Llama a DeepSeek API (fallback económico)."""
    if not DEEPSEEK_API_KEY:
        return None, "DEEPSEEK_API_KEY no configurada (DeepSeek no disponible)"
    headers = {
        "Authorization": f"Bearer {DEEPSEEK_API_KEY}",
        "Content-Type": "application/json"
    }
    payload = {
        "model": "deepseek-chat",
        "messages": [{"role": "user", "content": prompt_text}],
        "temperature": 0.2,
        "max_tokens": 3000,
    }
    try:
        response = requests.post(
            "https://api.deepseek.com/v1/chat/completions",
            headers=headers,
            json=payload,
            timeout=30
        )
        if response.status_code == 200:
            data = response.json()
            return data["choices"][0]["message"]["content"].strip(), None
        if response.status_code == 402 or "insufficient_quota" in response.text:
            return None, "quota_exceeded"
        return None, f"DeepSeek error: {response.status_code} - {response.text[:200]}"
    except Exception as e:
        return None, f"DeepSeek exception: {str(e)}"


def _fallback_message(reason: str, skill_name: str = "SDET Review") -> str:
    return f"""
## ⚠️ {skill_name} — No disponible

**Motivo:** {reason}

**Impacto:** El análisis no se pudo generar. El merge no está bloqueado.

**Acción sugerida:**
- Configurar `OPENAI_API_KEY` o `DEEPSEEK_API_KEY` como secretos en GitHub.
- Recargar créditos en OpenAI/DeepSeek.
- Luego re-ejecutar el workflow desde Actions → Re-run jobs.
"""


def call_openai_with_fallback(prompt_text: str, skill_name: str = "SDET Review") -> str:
    """
    Intenta OpenAI primero, si falla por cuota intenta DeepSeek.
    Si ambos fallan, retorna un mensaje de fallback (no rompe el workflow).
    """
    result = None
    error_msg = None

    # 1. OpenAI
    if OPENAI_API_KEY:
        result, error_msg = call_openai_primary(prompt_text)
        if result:
            print("✅ Análisis generado con OpenAI")
            return result
        if error_msg == "quota_exceeded":
            print("⚠️ Cuota de OpenAI agotada. Intentando con DeepSeek...")
        else:
            print(f"❌ Error en OpenAI: {error_msg}")
            # Si no es error de cuota, no intentamos DeepSeek (puede ser otro fallo)
            if "quota" not in error_msg.lower():
                # Pero aún así, podemos intentar DeepSeek como alternativa, opcional
                pass

    # 2. Fallback a DeepSeek
    if DEEPSEEK_API_KEY:
        result, error_msg = call_deepseek(prompt_text)
        if result:
            print("✅ Análisis generado con DeepSeek (fallback)")
            return result
        if error_msg == "quota_exceeded":
            print("⚠️ Cuota de DeepSeek también agotada.")
        else:
            print(f"❌ Error en DeepSeek: {error_msg}")

    # 3. Si llegamos aquí, no hay resultado
    reason = "No se pudo obtener análisis: OpenAI y DeepSeek no disponibles (sin API key, cuota agotada o error)."
    print(f"❌ {reason}")
    return _fallback_message(reason, skill_name)


# ------------------------------------------------------------------
# Función principal que usan los scripts (mantiene compatibilidad)
# ------------------------------------------------------------------
def call_openai(prompt: str) -> str:
    """
    Mantiene la interfaz esperada por los scripts.
    Usa fallback automático y nunca rompe el workflow.
    """
    # Detecta skill por el prompt (opcional, puedes pasar un nombre)
    if "estrategia de pruebas" in prompt or "Testing & Coverage" in prompt:
        skill = "SDET Testing & Coverage Review"
    elif "performance" in prompt.lower() or "escalabilidad" in prompt:
        skill = "SDET Performance Review"
    elif "seguridad" in prompt or "security" in prompt.lower():
        skill = "SDET Security Review"
    else:
        skill = "SDET Functional Review"
    return call_openai_with_fallback(prompt, skill)


def write_output(content: str, path: str) -> None:
    try:
        with open(path, "w", encoding="utf-8") as f:
            f.write(content)
        print(f"✅ Output guardado en: {path}")
        # No imprimimos todo el contenido para no saturar logs, pero está bien
        # print(content)  # opcional
    except Exception as e:
        print(f"ERROR al escribir output en {path}: {e}", file=sys.stderr)
        # No hacemos sys.exit(1) porque el fallback ya generó un mensaje