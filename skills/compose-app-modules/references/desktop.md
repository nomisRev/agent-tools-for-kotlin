# app/desktop

Applies when you configure or change the desktop entry point.


```yaml
# app/desktop/module.yaml
product: jvm/app

apply:
  - ../../kotlin-2.5.module-template.yaml

dependencies:
  - ../shared
  - $compose.desktop.currentOs
  - $libs.kotlinx.coroutines.swing
  - $libs.java.keyring

settings:
  compose: enabled
  jvm:
    mainClass: gavel.desktop.MainKt
```

```kotlin
fun main() = application {
  val graph = remember {
    val baseUrl = System.getenv("GAVEL_URL") ?: "http://localhost:8080"
    Graph.create(baseUrl, store = keychainSessionStore(baseUrl))
  }
  DisposableEffect(graph) { onDispose { graph.close() } }
  Window(onCloseRequest = ::exitApplication, title = "Gavel") { App(graph) }
}
```

`kotlinx-coroutines-swing` is required: it provides `Dispatchers.Main` on the desktop. Without it
the app compiles and then fails at start-up with "Module with the Main dispatcher is missing".

## The session in the OS keychain

```toml
# libs.versions.toml
java-keyring = { module = "com.github.javakeyring:java-keyring", version = "1.0.4" }
```

```kotlin
// app/desktop/src/gavel/desktop/KeychainSessionStore.kt
fun keychainSessionStore(baseUrl: String): SessionStore = sessionStore(
  read = { keychain { it.passwordOrNull(baseUrl)?.takeUnless { text -> text == SIGNED_OUT } } },
  write = { text -> keychain { it.write(baseUrl, text) } },      // PasswordAccessException: raise(StoreUnavailable)
  delete = { keychain { /* deletePassword; if it throws: write SIGNED_OUT, then delete if allowed */ } },
)

private suspend fun <A> Raise<StoreUnavailable>.keychain(use: context(Raise<StoreUnavailable>) (Keyring) -> A): A =
  withContext(Dispatchers.IO) {
    try {
      Keyring.create().use { use(this@keychain, it) }
    } catch (_: BackendNotSupportedException) {
      raise(StoreUnavailable)
    } catch (_: LinkageError) {
      raise(StoreUnavailable)
    }
  }
```

- `com.github.javakeyring:java-keyring` 1.0.4 stores a secret in the macOS Keychain, the Windows
  Credential Manager or the Linux Secret Service. It is a dependency of the desktop module only;
  `app/shared` knows the `SessionStore` interface (`compose-navigation`, session). The session is
  never written to a file on desktop, and the secret never passes a command line.
- One entry: service `gavel`, account = the server's address, so two servers do not share one.
  Two running apps of the same user and server do share it: a refresh by one replaces the token
  the other holds, and after the server's grace the other's next refresh ends the sign-in for both.
- `getPassword` and `deletePassword` throw the same `PasswordAccessException` for "no such entry"
  and for a refusal, so only what cannot be mistaken counts as done. A save is done when
  `setPassword` returned. A clear is done when `deletePassword` returned, or, when it threw, when
  a marker (`signed-out`) could be written in the entry's place: that write fails on a keychain
  that refuses, and then the clear failed and is `StoreUnavailable`. An entry holding the marker
  reads as nothing stored. A read cannot tell the two apart; both start signed out and neither
  removes anything.
- No backend for the machine (`BackendNotSupportedException`) and a native library that does not
  load (`LinkageError`) are `StoreUnavailable`, caught where the keyring is created: Arrow's
  `catch` rethrows a `LinkageError`, so nothing further up would turn it into a signed-out start.
- The calls block and the first loads a native library: run them on `Dispatchers.IO`.
- On macOS the entry belongs to the program that created it, here the JVM's `java`. That program
  reads and replaces it without a dialog (seen on macOS with the toolchain's JDK); a different
  JDK makes macOS ask the user first, and the app shows the sign-in screen after five seconds of
  waiting. On JDK 25 the library's native load prints "A restricted method in java.lang.System
  has been called" once at start; it works.
- `security find-generic-password -s gavel >/dev/null && echo exists` says whether the entry
  exists without printing it. Never add `-w` or `-g` in a check: they print the secret.
