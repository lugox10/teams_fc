"""
Módulo base compartido por los 4 scripts SDET.
Maneja: lectura del diff, contexto del proyecto, llamada a OpenAI, escritura de output.
"""
import os
import sys


MAX_DIFF_CHARS = 12000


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


def call_openai(prompt: str) -> str:
    try:
        from openai import OpenAI
        api_key = os.environ.get("OPENAI_API_KEY", "")
        if not api_key:
            print("ERROR: OPENAI_API_KEY no configurada como secret.", file=sys.stderr)
            sys.exit(1)

        client = OpenAI(api_key=api_key)
        response = client.chat.completions.create(
            model="gpt-4o",          # gpt-4o tiene contexto grande y mejor calidad
            messages=[{"role": "user", "content": prompt}],
            temperature=0.2,
            max_tokens=3000,
        )
        return response.choices[0].message.content.strip()

    except Exception as e:
        print(f"ERROR al llamar a OpenAI: {e}", file=sys.stderr)
        sys.exit(1)


def write_output(content: str, path: str) -> None:
    try:
        with open(path, "w", encoding="utf-8") as f:
            f.write(content)
        print(f"✅ Output guardado en: {path}")
        print(content)
    except Exception as e:
        print(f"ERROR al escribir output en {path}: {e}", file=sys.stderr)
        sys.exit(1)