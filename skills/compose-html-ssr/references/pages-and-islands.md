# Pages and islands

Applies when writing a page, the route that serves it, an island, its state or its styles.

## The document

Copy [Page.kt](../assets/Page.kt) to `server/src/<name>/page/`: the head, the stylesheet, the
content as the body and the bundle's `<script type="module">`. Every page calls it, so the script
and the styles are on every page; a page without an island loads the bundle and hydrates nothing.

## A page and its route

```kotlin
// server/src/<name>/home/Home.kt
fun Route.homeRoutes(visitors: Visitors) {
  authenticateWithOptional(visitors) { home() }
}

context(_: VisitorContext)
private fun Route.home() {
  get("/") {
    val clicks: Int? by call.queryParameters
    if ((clicks ?: 0) < 0) call.respond(HttpStatusCode.BadRequest)
    else {
      val user = call.visitor.user
      call.respondComposeDocument(key = "home") { Home(user, clicks ?: 0) }
    }
  }
}

@Composable
fun Home(user: User?, clicks: Int) {
  Page(title = "Tally", user = user) {
    H1 { Text("Tally") }
    HydrationRoot(clicks, Int::toString, hydrationId = HYDRATION_PROBE_ID) { HydrationProbe(it) }
  }
}
```

- `val clicks: Int? by call.queryParameters` (`io.ktor.server.util.getValue`) reads the parameter
  named like the property and converts it; null when absent.
- Before the first sign-in slice there is no `visitors`: `homeRoutes()` is a plain `get("/")` and
  `Page(title)` takes no user, as the copied `Page.kt` is.
- The order in a handler: read and validate the request, load (a use case inside
  `persistence.transact`), then render. `respondComposeDocument` renders the whole document into
  memory before it sends a byte: an exception leaves no half page, and the response has a
  `Content-Length`.
- `key` names the page, not the URL or the user: the library reuses rendering storage per key.
- The page composable takes plain data. It has no context parameters and calls no use case.
- A feature's routes are one `xRoutes(visitors)` function called from `Application.app`, with its
  collaborators as context parameters passed by name there (`ktor-service-lifecycle`). Register
  `staticResources("/", "static")` last: it answers every GET that no page claimed.
- A form posts to the server, which answers with a redirect to a page (Post/Redirect/Get), or the
  same form again with its status and errors: [forms-and-sessions](forms-and-sessions.md).
- The header that shows who is signed in is part of `Page(title, user: User?)`
  (Tally `server/src/tally/page/Page.kt`); the route reads `call.visitor.user` before rendering
  ([forms-and-sessions](forms-and-sessions.md)).

## An island

```kotlin
// web/src/<name>/web/HydrationProbe.kt
const val HYDRATION_PROBE_ID: String = "hydration-probe"

@Composable
fun HydrationProbe(initialClicks: Int) {
  var clicks by remember(initialClicks) { mutableStateOf(initialClicks) }
  Div(attrs = { classes(TallyStyles.probe) }) {
    Output(attrs = { classes(TallyStyles.clicks) }) { Text("$clicks") }
    Button(attrs = { type(ButtonType.Button); onClick { clicks++ } }) { Text("Count a click") }
  }
}
```

```kotlin
// browser/src/<name>/browser/Main.kt
fun main() {
  if (onPage(HYDRATION_PROBE_ID)) {
    hydrateRoot(String::toInt, hydrationId = HYDRATION_PROBE_ID) { HydrationProbe(it) }
  }
}

// `hydrateRoot` throws a `HydrationStateException` when its root is not on the page.
private fun onPage(hydrationId: String): Boolean =
  js("document.querySelector('[data-compose-hydration-root=\"' + hydrationId + '\"]') !== null")
```

- The server writes the island's markup inside `<div data-compose-hydration-root="<id>">` and its
  state after it as `<script data-compose-hydration-state="escaped-text-v1"
  data-compose-hydration-for="<id>" type="text/plain">…</script>`. The browser decodes that text
  and composes the island onto the existing nodes; it does not replace them.
- Encoder and decoder are a pair: `Int::toString` with `String::toInt`. State of several fields is
  a `@Serializable` class in `web` (or `api`), encoded with `Json.encodeToString` on the server and
  decoded with `Json.decodeFromString` in the browser.
- `main` holds one `hydrateRoot` per island of the application, each behind `onPage`. Every page
  loads the bundle, and `hydrateRoot` for a root that is not on the page throws a
  `HydrationStateException` ("Expected exactly one Compose hydration root, but found 0"), which a
  browser check reports as a page error on every page without that island.
- First render must equal the server's: derive it from the state alone. No clock, random value or
  browser-only branch in what the first composition emits.
- Event handlers are dead until the bundle has loaded and hydrated. What must work at once is a
  link or a form.

## Styles

```kotlin
// web/src/<name>/web/TallyStyles.kt
object TallyStyles : StyleSheet(usePrefix = false) {
  val button by style { padding(8.px, 16.px); cursor("pointer") }
  init { "body" style { margin(0.px) } }
}
```

`Page` writes it with `Style(TallyStyles)`. A property the DSL lacks is
`property("font-variant-numeric", "tabular-nums")`. Import the `org.jetbrains.compose.web.css`
functions by name: `tack fmt` keeps explicit imports.
