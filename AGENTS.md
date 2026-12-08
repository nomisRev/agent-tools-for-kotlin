# tack

The shared agent gear for Kotlin projects: one command (`bin/tack`, on the PATH), the skills
(`skills/`), the agent roles (`agents/`), the templates `tack init` writes (`templates/`) and the
checks that keep them true (`verification/`). Projects link or copy the skills and roles; they
never copy the tools.

## Rules

- Answers short and technical. Answer a question before editing.
- Nothing in `bin/` or `libexec/` names a module, a package or an application. A module is an
  argument or is read from the build (`project.yaml`); what only one project knows lives in that
  project (`tack.toml`, `scripts/stack.d/`).
- A skill explains the pattern, generalised. Code in a skill or asset is copied as it is, so it
  follows the comment rule of the projects: only what the code cannot say.
- A verb prints the outcome first and last, the failures, and what to run next. The exit status is
  the outcome.
- Commit only when asked.

## Layout

```
bin/tack                 finds the project (project.yaml, settings.gradle(.kts), else git) and runs a verb
libexec/<verb>           build, test (gradle: both for a Gradle project), fmt, dep, ij, stack, ui, device, skills, workflow, workflow-metrics, init
libexec/ktfmt.version    the formatter every project uses, with its checksum beside it
skills/                  the skills, and packs.toml: which belong together
libexec/skills           links or copies what a project's tack.toml selects into its .agents/skills
agents/claude, codex     the implementer and reviewer roles
templates/               what `tack init` writes once
verification/            tool tests, skill checks and the probe module that compiles skill assets
gradle-plugin/           the Gradle plugin io.github.nomisrev.dev-tools, and the generator of libexec/gradle-inspection
```

`build` and `test` have two backends, chosen by what the project root holds: the Kotlin Toolchain
(`project.yaml`, in `libexec/build` and `libexec/test`) and Gradle (`settings.gradle(.kts)`, in
`libexec/gradle`). Both print the same outcome lines. Gradle supports `tack dep jar` and `tack test --inspect`.

The Gradle tasks behind `dep jar`, `dep klib` and `test --inspect` are written once, in
`gradle-plugin/src`. The init scripts in `libexec/gradle-inspection` are generated from them: edit
the sources, then run `gradle-plugin/generate-init-scripts`. tack never needs the plugin applied.

## After a change

```
verification/check-skills            metadata, links, the versions skills were written against
verification/test-runner             tack build, tack test, tack device
verification/test-tools              tack dep, tack ij, tack ui, tack stack log
verification/test-ide                IDE launch accounting and scoped search candidates
verification/test-gradle-inspection  offline binary and XML checks (installed Gradle and JDK)
verification/test-gradle             tack build and tack test in a Gradle project
verification/test-gradle-plugin      the plugin's tasks, and tack beside the plugin (installed Gradle and JDK)
verification/test-stack              tack stack
verification/test-formatter          tack fmt
verification/test-workflow           tack workflow
verification/test-workflow-metrics   tack workflow-metrics
verification/test-install            tack init, tack skills
cd verification && tack test probe   the copyable assets against PostgreSQL (needs Docker)
verification/record-evidence         all of the above, then fingerprints in evidence.json
```
