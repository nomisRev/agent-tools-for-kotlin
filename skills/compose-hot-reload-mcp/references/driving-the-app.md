# Workflow

Applies when you read the semantic tree, type, click, scroll or screenshot the running app.


1. `status`. Right after the server starts it answers `{"connected": false}`; it attaches within
   a few seconds. Poll until `connected: true` before anything else.
2. `get_semantic_tree`. Each node has an `id`, its `text`, its `testTag`, its `actions` and its
   bounds. Find nodes by `testTag` or text.
3. Act: `type_text {nodeId, text}` sets the content of a text field; `click {nodeId}` clicks.
4. Read the tree again and check for the text you expect. Poll with a bounded timeout: the UI
   updates asynchronously, and a successful `click` does not mean recomposition has finished.
5. `take_screenshot` when the look matters, not only the content.

- `type_text` works on `TextFieldState` fields although the node lists only click actions. The tree
  (and Android's layout tree) exposes password text. Test tags of children inside a clickable
  `Card` are merged into the card. Wait on a tag only the target screen has, not on text another
  screen may also show.
- `scroll {nodeId, deltaY}` works on a `LazyColumn`; the tree holds only composed (visible) items.
  No pull-to-refresh gesture exists.
- `resize_window` breaks screenshots (offset, partly grey) until the window is resized back; the tree
  keeps working. Screenshots capture whatever covers the window, and when another application covers
  it the UI can stop updating while clicks still report success: `restart` cured it.
- Node ids change when the screen changes and after a reload. Fetch a fresh tree before acting;
  never reuse ids from an earlier tree.
- Without the MCP tools in the session, drive the app from the shell with `tack ui`, a client
  of the same server: `tack ui click submit && tack ui wait 'Signed in'` (each step waits for
  its target), `tree`, `type <tag> <text>`, `shot <name>`, and `call <tool> '{json}'` for the rest.
- A walkthrough that needs a listing to close does not wait out the closing time:
  `tack stack close <listing-id>` moves an open listing's closing time to two seconds from now.
- Give every node an agent or a test must find a `Modifier.testTag("name")`
  (`compose-testing`); tags make the tree usable.
