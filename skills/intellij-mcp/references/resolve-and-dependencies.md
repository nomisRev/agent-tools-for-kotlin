# Resolve a call and list libraries

Applies when resolving which overload a call uses, or listing the project's libraries.

## What does this call resolve to?

```json
{"name": "get_symbol_info", "arguments": {"filePath": "src/Routing.kt", "line": 10, "column": 20, "projectPath": "<repo>"}}
```

Returns the resolved overload with its full signature, its documentation, and where it is declared.
The position must be in a project file; a path into a library archive is rejected. To learn about
a library function, point at a place in the project that uses it.

## Which libraries are there

`get_project_dependencies` lists library names, sometimes with version and source. It is not the
resolved classpath of a module; for the resolved versions use `tack dep list -m <module> [text]`, and for where a library comes from
`./kotlin show dependencies -m <module>` (`kotlin-toolchain-project`).
