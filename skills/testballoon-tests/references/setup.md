# Setup, per module

Applies when adding TestBalloon to a module or when suites are not found or selection does not work.

```yaml
# module.yaml
test-dependencies:
  - $libs.testballoon.framework.core

test-settings:
  kotlin:
    compilerPlugins:
      - id: de.infix.testBalloon
        dependency: $libs.testballoon.compiler.plugin
```

```toml
# libs.versions.toml
testballoon-framework-core = { module = "de.infix.testBalloon:testBalloon-framework-core", version.ref = "testballoon" }
testballoon-compiler-plugin = { module = "de.infix.testBalloon:testBalloon-compiler-plugin", version.ref = "testballoon" }
```

- The compiler plugin finds the suites. Nothing else is generated or registered by hand; the
  `testModuleRegex` option and the hand-written JVM entry point that older versions needed are
  gone (the option is now rejected as unsupported).
- Do not set `TESTBALLOON_INCLUDE_PATTERNS` in `module.yaml`. A value there cannot be overridden,
  which makes selecting tests impossible. `tack test` passes it per run; see "Running".
