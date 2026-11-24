# Before the first call

Applies when making the first IntelliJ MCP call, or registering the server.

## Before the first call

- IntelliJ must be running with the project open. Without an open project every call fails.
- A raw tool call (`tack ij call`, or the MCP tool itself) passes `projectPath`, the absolute path of
  the repository; omitting it produced a selection error even with one project open. The other
  `tack ij` commands add it.
- `get_project_status` should report ready, with indexing inactive, before results are trusted.

## Setup

The server runs inside IntelliJ IDEA (Settings, Tools, MCP Server). It is not registered in this
repository's `.mcp.json`, because its port belongs to the local IDE installation; register it in
your own agent configuration with the URL the IDE shows.
