"""
Módulo base compartido por los 4 scripts SDET.
Estrategia de proveedores (en orden de prioridad):
  1. Gemini 2.0 Flash   — gratuito, 1500 req/día  (GEMINI_API_KEY)
  2. DeepSeek Chat      — casi gratuito            (DEEPSEEK_API_KEY)
  3. OpenAI gpt-4o      — pago, máxima calidad     (OPENAI_API_KEY)
  4. Fallback           — aviso en el PR, nunca rompe el job
"""
import os
import sys
import requests

MAX_DIFF_CHARS = 20000

# ─────────────────────────────────────────
# API Keys
# ─────────────────────────────────────────
GEMINI_API_KEY   = os.environ.get("GEMINI_API_KEY",   "")
DEEPSEEK_API_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
OPENAI_API_KEY   = os.environ.get("OPENAI_API_KEY",   "")


# ─────────────────────────────────────────
# Lectura de archivos
# ─────────────────────────────────────────

def read_diff(path: str = "pr_diff.diff") -> str:
    try:
        # ✅ SOLUCIÓN: ignorar errores de codificación (bytes no válidos en UTF-8)
        with open(path, "r", encoding="utf-8", errors="ignore") as f:
            content = f.read().strip()
        if not content:
            return "[DIFF VACÍO — no se detectaron cambios en archivos de código]"
        if len(content) > MAX_DIFF_CHARS:
            content = content[:MAX_DIFF_CHARS] + "\n\n[... diff truncado ...]"
        return content
    except FileNotFoundError:
        return "[DIFF NO DISPONIBLE — archivo pr_diff.diff no encontrado]"


def read_project_context(path: str = "TEAMS_FC_CONTEXT.md") -> str:
    try:
        # ✅ También añadimos errors='ignore' por seguridad
        with open(path, "r", encoding="utf-8", errors="ignore") as f:
            return f"\n\n## Contexto del proyecto\n{f.read().strip()}\n"
    except FileNotFoundError:
        return ""


def get_pr_context() -> dict:
    return {
        "title":     os.environ.get("PR_TITLE",   "(sin título)"),
        "body":      os.environ.get("PR_BODY",    "(sin descripción)"),
        "base_ref":  os.environ.get("BASE_REF",   "(rama base desconocida)"),
        "pr_number": os.environ.get("PR_NUMBER",  "?"),
    }


# ─────────────────────────────────────────
# Proveedores — nombres privados con _
# para no colisionar con call_openai público
# ─────────────────────────────────────────

def _provider_gemini(prompt_text: str) -> tuple:
    """Gemini 2.0 Flash — gratuito, 1500 req/día."""
    if not GEMINI_API_KEY:
        return None, "GEMINI_API_KEY no configurada"
    url = (
        "https://generativelanguage.googleapis.com/v1beta/models/"
        f"gemini-2.0-flash:generateContent?key={GEMINI_API_KEY}"
    )
    payload = {
        "contents": [{"parts": [{"text": prompt_text}]}],
        "generationConfig": {"temperature": 0.2, "maxOutputTokens": 3000},
    }
    try:
        resp = requests.post(url, json=payload, timeout=60)
        if resp.status_code == 200:
            data = resp.json()
            text = data["candidates"][0]["content"]["parts"][0]["text"]
            return text.strip(), None
        elif resp.status_code in (429, 403):
            return None, "quota_exceeded"
        else:
            return None, f"Gemini error {resp.status_code}: {resp.text[:200]}"
    except (KeyError, IndexError):
        return None, "Gemini respuesta inesperada"
    except Exception as e:
        return None, f"Gemini exception: {e}"


def _provider_deepseek(prompt_text: str) -> tuple:
    """DeepSeek Chat — muy barato (~$0.001 por review)."""
    if not DEEPSEEK_API_KEY:
        return None, "DEEPSEEK_API_KEY no configurada"
    headers = {
        "Authorization": f"Bearer {DEEPSEEK_API_KEY}",
        "Content-Type": "application/json",
    }
    payload = {
        "model": "deepseek-chat",
        "messages": [{"role": "user", "content": prompt_text}],
        "temperature": 0.2,
        "max_tokens": 3000,
    }
    try:
        resp = requests.post(
            "https://api.deepseek.com/v1/chat/completions",
            headers=headers,
            json=payload,
            timeout=60,
        )
        if resp.status_code == 200:
            return resp.json()["choices"][0]["message"]["content"].strip(), None
        elif resp.status_code in (402, 429):
            return None, "quota_exceeded"
        else:
            return None, f"DeepSeek error {resp.status_code}: {resp.text[:200]}"
    except Exception as e:
        return None, f"DeepSeek exception: {e}"


def _provider_openai(prompt_text: str) -> tuple:
    """OpenAI gpt-4o — pago, último recurso."""
    if not OPENAI_API_KEY:
        return None, "OPENAI_API_KEY no configurada"
    try:
        from openai import OpenAI
        client = OpenAI(api_key=OPENAI_API_KEY)

        # Intenta responses.create si está disponible, sino chat.completions
        if hasattr(client, "responses") and hasattr(client.responses, "create"):
            response = client.responses.create(
                model="gpt-4o",
                input=prompt_text
            )
            return response.output_text, None
        else:
            response = client.chat.completions.create(
                model="gpt-4o",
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


# ─────────────────────────────────────────
# Orquestador — prueba proveedores en orden
# ─────────────────────────────────────────

# Orden: Gemini (gratis) → DeepSeek (barato) → OpenAI (pago)
_PROVIDERS = [
    ("Gemini 2.0 Flash", _provider_gemini),
    ("DeepSeek Chat",    _provider_deepseek),
    ("OpenAI gpt-4o",    _provider_openai),
]


def _detect_skill(prompt: str) -> str:
    p = prompt.lower()
    if "estrategia de pruebas" in p or "testing & coverage" in p or "cobertura" in p:
        return "SDET Testing & Coverage Review"
    elif "performance" in p or "escalabilidad" in p or "rendimiento" in p:
        return "SDET Performance Review"
    elif "seguridad" in p or "security" in p or "autenticaci" in p:
        return "SDET Security Review"
    else:
        return "SDET Functional Review"


def _fallback_message(skill_name: str) -> str:
    configured = [
        var for var in ["GEMINI_API_KEY", "DEEPSEEK_API_KEY", "OPENAI_API_KEY"]
        if os.environ.get(var)
    ]
    configured_str = (
        ", ".join(f"`{v}`" for v in configured)
        if configured else "ninguna key configurada"
    )
    return f"""## ⚠️ {skill_name} — Análisis no disponible

**Motivo:** Ningún proveedor de IA pudo generar el análisis.
**Keys configuradas:** {configured_str}

**Posibles causas:**
- Cuota agotada en todos los proveedores configurados
- API key inválida o expirada
- Error de red en el runner

**Acción sugerida:**
1. Verifica las keys en **Settings → Secrets → Actions**
2. Recarga créditos si aplica
3. Re-ejecuta desde **Actions → Re-run failed jobs**

**Proveedores soportados (agrega al menos uno):**
| Secret | Proveedor | Costo |
|--------|-----------|-------|
| `GEMINI_API_KEY` | Gemini 2.0 Flash | Gratis (1500 req/día) |
| `DEEPSEEK_API_KEY` | DeepSeek Chat | ~$0.001/review |
| `OPENAI_API_KEY` | OpenAI gpt-4o | Pago |

> 💡 El merge no está bloqueado. Esta revisión es orientadora.""".strip()


# ─────────────────────────────────────────
# API pública — única función que usan
# los 4 scripts (nombre mantenido por
# compatibilidad)
# ─────────────────────────────────────────

def call_openai(prompt: str) -> str:
    """
    Nombre mantenido para compatibilidad con los 4 scripts existentes.
    Internamente prueba Gemini → DeepSeek → OpenAI en orden.
    Nunca lanza excepción — en el peor caso retorna un mensaje de aviso.
    """
    skill_name = _detect_skill(prompt)

    for name, fn in _PROVIDERS:
        result, error = fn(prompt)
        if result:
            print(f"✅ Análisis generado con {name}")
            return result
        elif error == "quota_exceeded":
            print(f"⚠️ {name}: cuota agotada — probando siguiente proveedor...")
        else:
            print(f"❌ {name}: {error} — probando siguiente proveedor...")

    print("❌ Ningún proveedor disponible. Publicando aviso en el PR.")
    return _fallback_message(skill_name)


# ─────────────────────────────────────────
# Escritura de output
# ─────────────────────────────────────────

def write_output(content: str, path: str) -> None:
    try:
        with open(path, "w", encoding="utf-8") as f:
            f.write(content)
        print(f"✅ Output guardado en: {path}")
    except Exception as e:
        print(f"ERROR al escribir {path}: {e}", file=sys.stderr)
        sys.exit(1)