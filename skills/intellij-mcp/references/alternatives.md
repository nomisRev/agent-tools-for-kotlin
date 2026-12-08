# Alternatives and limits

Applies when IntelliJ is unavailable, or the need is bytecode, tests or compile errors.

## Not a replacement for

| Need | Use instead |
|---|---|
| Everything a jar contains, package by package | no equivalent; search by name |
| IntelliJ not running, or its tools not connected | `tack dep find <name>`, `tack dep grep <regex> -a <artifact>`, `tack dep src <artifact>`: the same sources, unpacked into `build/dep/src/` |
| Search limited to one dependency | `tack dep grep <regex> -a <artifact>` |
| Bytecode, descriptors, synthetic members | `tack dep javap <artifact> <class> -c` |
| Failing tests and their stack traces | `tack test` (`testballoon-tests`) |
| Running tests | `tack test`; `execute_run_configuration` found the run point of a test but did not return a result within 60 seconds |
| Compile errors | `tack build <module>` |

## Not verified

Multiplatform source sets, projects with several versions of
one library, and a dependency that has no sources jar at all.

For Gradle projects, use `tack dep jar <dependency> -m <module> --kind type --query <name>`.
Use `--kind bytecode` with an exact class name to inspect its implementation.
`tack test --inspect --module <module> --name <text> --lines 0` reads the existing failure trace.
