# Exercised and not verified

Applies when you report what was verified, or choose between a presenter test, a UI test and this skill.

On Toolchain 0.14.0 the desktop run flag, MCP startup command and available tools were
checked against the bundled Gavel project. The server identified itself as Compose Hot Reload
MCP 1.2.0. The UI walkthrough below used the earlier wrapper.

Kotlin Toolchain 0.13.0, Compose Hot Reload MCP 1.2.0, Compose desktop 1.12.1, on macOS. Verified
twice: on a single-module fixture with Codex, and on this project's `app/desktop` module with a
direct MCP client. In the second run the agent typed into the sign-up form, saw the shared
validation messages, signed up against the running server and PostgreSQL, and read the feed loaded
from the database.

## Tools

| Tool | Exercised |
|---|---|
| `status`, `list_windows`, `get_semantic_tree`, `take_screenshot`, `click`, `restart` | yes, with two clients |
| `type_text` | yes, on this project's form |
| `reload`, `await_reload`, `get_logs`, `get_ui_error` (healthy UI only) | yes, direct client |
| `scroll`, `resize_window` | yes, Gavel slices 2, 3 |
| `long_click`, `scroll_to_index`, `reset_ui` | no |

## Not verified

Recovery from a compile error, error reporting under a real runtime failure, several windows,
other operating systems, and installing the server permanently in an agent's configuration.

## When to use which check

| Question | Use |
|---|---|
| Does the logic handle every answer of the server? | presenter test (`compose-testing`) |
| Does a screen show a model, does a composable skip? | UI test (`compose-testing`) |
| Does the whole thing work together, does it look right? | this skill |

A check through the MCP server is evidence for the change you just made, not a regression test.
What must keep working gets a test.
