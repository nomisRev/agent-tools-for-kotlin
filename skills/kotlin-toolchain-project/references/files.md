# Files and project layout

Applies when creating project.yaml, the module directories or source packages. Kotlin Toolchain 0.14.0 (defaults Ktor 3.6.0, JDK 25; the project sets Kotlin 2.5.0-RC in `kotlin-2.5.module-template.yaml`); a module is addressed on the command line by its directory name.

## Files

```
project.yaml              # the module list
libs.versions.toml        # every third-party version, once
kotlin, kotlin.bat        # the wrapper; commit it
tack.toml                 # what `tack stack` starts, the Android package
scripts/                  # stack.d/; bundle and browser (web)
kotlin-2.5.module-template.yaml   # the Kotlin version and flags every module applies
compose.yaml              # PostgreSQL for a local run
api/          module.yaml  src/  test/
app/shared/   module.yaml  src/  test/       # the app: UI, presenters, navigation
app/desktop/  module.yaml  src/              # desktop entry point
app/android/  module.yaml  src/              # Android entry point
server/       module.yaml  src/  test/  resources/
```

All of these but the modules come from `tack init` (`bootstrap.md`). The web frontend has
`web/` and `browser/` in place of `app/` (`compose-html-ssr`).

```yaml
# project.yaml
modules:
  - api
  - app/android
  - app/desktop
  - app/shared
  - server
```

Keep the list sorted; the toolchain warns otherwise. A module is addressed on the command line by
its directory name: `-m shared`.

Sources live directly in `src/`, with packages as directories (`src/conduit/users/User.kt`);
tests in `test/`; platform-specific code in `src@jvm/`, `src@ios/`. Give each module its own root
package (`conduit.api`, `conduit.app`, `conduit`): the same package with a same-named file in
two modules produces two JVM classes with one name.


