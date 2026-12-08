# Start

Applies when you start the server and desktop app, or configure the MCP server in a client.


```
tack stack up desktop     # PostgreSQL, the server (waits for /ready) and the desktop app with hot reload
tack stack status         # what is running
tack stack down           # stops all of it, waits, and reports what is left
```

By hand, the same is `docker compose up -d --wait`, `GAVEL_ENV=dev ./kotlin run -m server` (see
`ktor-service-lifecycle`) and `./kotlin run -m desktop --compose-hot-reload`, each in the
background.

The toolchain supplies the JetBrains Runtime, the hot-reload agent, compilation and the source
watcher. Hot reload is the default for Compose JVM apps; pass the flag anyway to be explicit. Run
both in the background and wait for `/ready` before driving the UI (`tack stack` does).

## The MCP server

The MCP client starts it; the app runs separately.

```json
{
  "mcpServers": {
    "compose-hot-reload": {
      "command": "./kotlin",
      "args": ["compose-hot-reload-mcp-server"]
    }
  }
}
```

- For Claude Code this is `.mcp.json` in the project root. Codex takes the same command and
  arguments in `config.toml` under `[mcp_servers.<name>]`, with `startup_timeout_sec = 30`.
- The relative command assumes the client starts in the project root. Otherwise use the absolute
  path of the wrapper and add `--project-dir=/absolute/path/to/project`.
- The server and the app must use the same project and build directory. Do not pass `--build-dir`
  to only one of them.
- `.claude/settings.local.json` may list `compose-hot-reload` under `disabledMcpjsonServers`; the
  tools are then absent from the session even though `.mcp.json` configures the server.
- A client that asks for approval per tool needs the tools approved; a non-interactive run fails
  on the first call otherwise.
