import sys
import asyncio
from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

async def main():
    server_params = StdioServerParameters(
        command=sys.executable,  # usa el mismo Python que ejecuta el script
        args=["mcp_server.py"]
    )
    async with stdio_client(server_params) as (read, write):
        async with ClientSession(read, write) as session:
            await session.initialize()
            tools = await session.list_tools()
            print("Herramientas disponibles:")
            for tool in tools.tools:
                print(f"  - {tool.name}: {tool.description}")
            result = await session.call_tool("revisar_funcional", arguments={"file_path": "test.java"})
            print("\nResultado:")
            for content in result.content:
                print(content.text)

if __name__ == "__main__":
    asyncio.run(main())