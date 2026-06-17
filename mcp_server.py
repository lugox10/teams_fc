from fastmcp import FastMCP

# Crear el servidor
mcp = FastMCP(name="Teams-FC-Reviewer")

# Herramienta 1: Revisión funcional
@mcp.tool
def revisar_funcional(file_path: str) -> str:
    """
    Ejecuta una revisión funcional sobre un archivo de código.
    """
    # Aquí llamarás a tu script real más adelante
    return f"Revisión funcional del archivo: {file_path}"

# Herramienta 2: Revisión de seguridad
@mcp.tool
def revisar_seguridad(file_path: str) -> str:
    """
    Ejecuta una revisión de seguridad sobre un archivo de código.
    """
    return f"Revisión de seguridad del archivo: {file_path}"

# Ejecutar el servidor
if __name__ == "__main__":
    mcp.run(transport="stdio")