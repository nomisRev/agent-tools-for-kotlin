# Find and read a symbol

Applies when finding a library symbol or reading its declaration.

## Find a symbol in the libraries

```json
{"name": "search_symbol", "arguments": {"q": "respondText", "include_external": true, "limit": 20, "projectPath": "<repo>"}}
```

- `include_external: true` searches the SDK and the libraries as well as the project.
- Each result has a path, usually into a sources jar
  (`../../Library/Caches/JetBrains/Kotlin/.m2.cache/...jar!/commonMain/...kt`), and often a line
  and column.
- Matching is fuzzy: check the returned source before using a result. Overloads appear as
  separate results.
- Look at `more` and `partialResultReason`. A limited or partial answer is not proof that
  something does not exist; raise `limit` or narrow `q`.

## Read the declaration

```json
{"name": "read_file", "arguments": {"file_path": "<path returned above>", "offset": 1, "limit": 500, "projectPath": "<repo>"}}
```

- Pass the returned path unchanged. Archive paths and `jar://`, `file://`, `jrt://` URLs are
  accepted.
- A sources jar gives documentation, signatures and bodies.
- A `.class` file is decompiled: a Java class comes back with method bodies, a Kotlin class as
  signatures with `/* compiled code */`.
- **`limit` bounds the amount of output, not a contiguous range.** `offset=115, limit=40`
  returned lines 115-134 and 246-265, skipping the middle. Read with a generous limit (500
  returned the whole remainder) and check the line numbers and the truncation marker before
  concluding that a declaration is missing.
