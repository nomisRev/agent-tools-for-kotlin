# Kotlin formatting

Use the pinned [ktfmt](https://github.com/Kotlin/ktfmt) CLI through `tack fmt`. It needs Java on
`PATH` and Python 3.11 or newer. The first run downloads the release jar into `build/ktfmt/`;
every run verifies its SHA-256 before execution. The version is in `libs.versions.toml` and
the release asset digest is in `scripts/ktfmt.sha256`.

```sh
tack fmt check                         # all eligible Kotlin files; does not write sources
tack fmt format                        # format those files
tack fmt check --changed               # staged, unstaged and untracked Kotlin files
tack fmt format api/src app/shared/src  # selected directories (or individual files)
verification/test-formatter         # wrapper tests, without Java or network
```

Paths are relative to the invoking directory. With no paths, the scope is all tracked and
non-ignored untracked `.kt` and `.kts` files, including tests, verification
sources and skill assets. Build output and symlinks are excluded: the verification symlinks
are covered by their actual asset files. Explicit nonexistent, ignored or symlink paths are
errors. `--changed` checks current working files, including staged changes; it does not check
the Git index's contents independently. `format` never stages files.

The style is Google's two-space style, matching the existing project's indentation. Import
removal is disabled so formatting does not also make semantic decisions about imports used
by experimental Kotlin syntax. Formatting preflights the entire selection and refuses to
write any selected source if ktfmt reports a parsing failure.

Exit codes: `0` is clean/successful, `1` means formatting differs in check mode, and `2` means
the wrapper or formatter failed. A parse error is a failed check, never an excluded file.

ktfmt 0.65 parsed all 150 tracked regular Kotlin files on 2026-11-16, including the Kotlin 2.5
gate's full value classes, companion blocks/extensions, context parameters and both
destructuring forms, plus the app's explicit backing fields. Formatting temporary copies and
checking them again succeeded. The whole tree was then formatted in one commit of its own
(2026-11-16, listed in `.git-blame-ignore-revs`; its build and test run is in
[the baseline evidence](../verification/evidence/2026-11-16-ktfmt-baseline/checks.log)). From
then on a change formats the files it touches with `tack fmt format <paths>`, and `tack fmt check` is
clean before a commit (AGENTS.md, "Done means"). There is no hook or CI gate yet.

Dated results and reproducible compatibility probes are in the
[2026-11-16 quality review](../verification/evidence/2026-11-16-code-quality/checks.txt),
linked from the [evidence matrix](../verification/EVIDENCE.md).

When upgrading, update both the version and digest from the same official release, run the
wrapper tests, and repeat the full-source compatibility and idempotence checks. The formatter's
parser must support the project's compiler syntax before it can become a required check.
