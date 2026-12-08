# app/shared

Applies when you edit the shared module's `module.yaml`, catalog entries, dependencies or package layout.


```yaml
# app/shared/module.yaml
product:
  type: kmp/lib
  platforms: [jvm, android, iosArm64, iosSimulatorArm64]

apply:
  - ../../kotlin-2.5.module-template.yaml

dependencies:
  - ../../api: exported
  - $libs.spine.client
  - $libs.arrow.resilience
  - $libs.ktor.client.engine.defaults
  - $ktor.client.auth
  - $ktor.client.contentNegotiation
  - $ktor.serialization.kotlinx.json
  - $compose.runtime: exported
  - $compose.foundation
  - $compose.material3
  - $compose.ui
  - $libs.molecule.runtime
  - $libs.lifecycle.viewmodel.compose
  - $libs.lifecycle.runtime.compose
  - $libs.lifecycle.viewmodel.navigation3
  - $libs.navigation3.ui
  - $kotlin.serialization.json

test-dependencies:
  - $compose.uiTest
  - $libs.testballoon.framework.core
  - $libs.ktor.client.mock
  - $libs.turbine

test-dependencies@jvm:
  - $compose.desktop.currentOs

settings:
  ktor: enabled
  compose: enabled
  kotlin:
    serialization: enabled
```

(no `optIns` here: in `app/shared` it only produces "opt-in requirement marker is unresolved" warnings.)

plus the TestBalloon `test-settings` block from `testballoon-tests`.

```toml
# libs.versions.toml
[versions]
molecule = "2.2.0"
lifecycle = "2.11.0"
navigation3 = "1.2.0"
coroutines = "1.11.0"

[libraries]
turbine = { module = "app.cash.turbine:turbine", version = "1.2.1" }
molecule-runtime = { module = "app.cash.molecule:molecule-runtime", version.ref = "molecule" }
lifecycle-viewmodel-compose = { module = "org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "lifecycle" }
lifecycle-runtime-compose = { module = "org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose", version.ref = "lifecycle" }
lifecycle-viewmodel-navigation3 = { module = "org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3", version.ref = "lifecycle" }
navigation3-ui = { module = "org.jetbrains.androidx.navigation3:navigation3-ui", version.ref = "navigation3" }
kotlinx-coroutines-swing = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-swing", version.ref = "coroutines" }
ktor-client-engine-defaults = { module = "io.ktor:ktor-client-engine-defaults" }
ktor-client-mock = { module = "io.ktor:ktor-client-mock" }
androidx-activity-compose = { module = "androidx.activity:activity-compose", version = "1.13.0" }
```

- `compose: enabled` applies the Compose compiler and provides the `$compose.*` catalog. The
  Compose version is the toolchain's; do not pin Compose artifacts in `libs.versions.toml`.
- The lifecycle and navigation artifacts are the `org.jetbrains.androidx` ones. They are the
  multiplatform builds; the `androidx.*` coordinates are Android-only.
- The `api` module must list the same platforms as `app/shared`, `android` included.
- The two Ktor libraries without a version take it from the Ktor BOM.
- `$compose.desktop.currentOs` in the JVM tests supplies Skia. Without it a UI test fails with
  `NoClassDefFoundError: org.jetbrains.skia.Surface`.

```
app/shared/src/gavel/app/
  App.kt            # routes, NavDisplay, one entry per route      (compose-navigation)
  Graph.kt          # Graph: what lives as long as the app
  Session.kt        # SessionState, Session                         (compose-navigation)
  SessionStore.kt   # the store interface; each platform implements it
  ApiClient.kt      # HttpClient configuration                     (spine-client)
  mvi/Presenter.kt  mvi/Calls.kt                                   (compose-mvi-presenters)
  users/SignUp.kt   # events, model, presenter, screen of a small screen
  listings/ListingDetail.kt  ListingDetailPresenter.kt  ListingDetailCalls.kt
            ListingDetailLive.kt  ListingDetailScreen.kt           # a large screen, one role per file
app/shared/src@ios/gavel/app/KeychainSessionStore.kt   # iOS only: `src@ios` is the source set of both iOS targets
app/shared/test/        # presenter tests, every platform           (compose-testing)
app/shared/test@jvm/    # UI tests, when there are any
```

Code for one platform goes in `src@<platform>` beside `src` (`src@ios`, `src@jvm`, `src@android`),
with the same package. Prefer an interface in `src` that the entry-point module implements
(`SessionStore`: desktop and Android implement it in their own module); `src@ios` is used because
no iOS entry-point module exists.

Packages are features, as on the server. A small screen is one file with its events, model,
presenter and screen composable; a large one is split by role (`compose-mvi-presenters`).
