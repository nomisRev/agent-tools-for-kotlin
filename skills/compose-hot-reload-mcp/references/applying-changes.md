# Applying a source change

Applies when you edit source while the app runs, need to verify a reload, or stop the processes.


Edit the source. The toolchain's watcher compiles and reloads by itself.

- Verify by observing the change in the semantic tree or a screenshot. The reported flags are
  not proof: `status` shows `buildContinuous: false` although edits reload automatically, and an
  explicit `reload` may answer "no changed classes to reload" because the watcher already applied
  the edit.
- `await_reload` waits for a reload in progress; still check the UI afterwards.
- State survives a reload when the edited composable is not the one that owns the state. Editing
  the composable that holds a `remember` reset it; editing a sibling did not. In this project
  screen state lives in presenters, so check what matters after the edit.
- `restart` restarts the app and resets all state, including the session.
- `get_ui_error` and `get_logs` when the window is blank or a reload failed.

## Stopping

Run `tack stack down` once: it stops the desktop app, the server and PostgreSQL, waits, and
reports what is left. Do not follow it with process or container sweeps. By hand, stop the
`./kotlin run -m desktop` process group (it takes the dev-tools process with it; killing only the
`./kotlin` wrapper orphans the child JVM), stop the server with SIGTERM and run
`docker compose down`.
