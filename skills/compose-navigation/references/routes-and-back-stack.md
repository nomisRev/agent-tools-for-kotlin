# Routes and the back stack

Applies when you add a route or screen entry, navigate, or wire `NavDisplay` and its decorators.


```kotlin
// The shape of app/shared/src/gavel/app/App.kt, with fewer routes
@Serializable
sealed interface Route : NavKey {
  @Serializable data object Feed : Route
  @Serializable data object SignUp : Route
  @Serializable data class Article(val slug: Slug) : Route
}

/** Lets the back stack be saved and restored: every route is listed once. */
private val routes = SavedStateConfiguration {
  serializersModule = SerializersModule {
    polymorphic(NavKey::class) {
      subclass(Route.Feed::class, Route.Feed.serializer())
      subclass(Route.SignUp::class, Route.SignUp.serializer())
      subclass(Route.Article::class, Route.Article.serializer())
    }
  }
}

@Composable
fun App(graph: Graph) {
  val backStack = rememberNavBackStack(routes, Route.Feed)
  MaterialTheme {
    NavDisplay(
      backStack = backStack,
      onBack = { backStack.removeLastOrNull() },
      entryDecorators = [rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()],
      entryProvider = entryProvider {
        entry<Route.SignUp> {
          val (model, send) = present<SignUpEvent, SignUpModel> { events ->
            signUpPresenter(events, graph.session::signIn, client = graph.client)
          }
          SignUpScreen(model, send)
        }
        entry<Route.Feed> {
          val (model, send) = present<FeedEvent, FeedModel> { events ->
            feedPresenter(events, client = graph.client)
          }
          FeedScreen(model, send, onOpen = { backStack.add(Route.Article(it)) })
        }
        entry<Route.Article> { route -> ... }
      },
    )
  }
}
```

- A route is a `@Serializable` value of a sealed interface that extends `NavKey`. Its arguments
  are typed values from the `api` module (`Slug`, `ArticleId`), which are already serializable.
- `rememberNavBackStack(routes, start)` keeps the back stack in saved state, so it survives an
  Android activity being recreated. A back stack in plain `remember` would reset to the start
  screen on every rotation. Outside Android the serializers cannot be found by reflection, so
  every route is registered in the `SavedStateConfiguration`; add a line there with each new route.
- The back stack is a list you own. Navigating is editing it:

  | Want | Write |
  |---|---|
  | Open a screen | `backStack.add(Route.Article(slug))` |
  | Go back | `backStack.removeLastOrNull()` |
  | Replace everything (after sign-in, sign-out) | `backStack.add(root); backStack.removeAll { it != root }` (the root first, so the stack is never empty) |

- There is no navigation controller and no string route. Do not put the back stack in a
  presenter.
- Both decorators are required: `rememberViewModelStoreNavEntryDecorator()` gives every entry its
  own ViewModel store, so a presenter lives while its entry is on the back stack and is cleared
  when the entry is removed; the saveable one does the same for `rememberSaveable`.
- An entry does three things: `present(...)` with the presenter and its dependencies, the screen
  call, and navigation callbacks. Nothing else. The result is destructured by name,
  `val (model, send) = present<...> { }`; `Presented` has named properties and no brackets form.
  The context arguments are passed by name (`client = graph.client`).
- A sign-in does not edit the back stack. It sets the session, and the session redirect in `App`
  replaces the routes (`session.md`).
- An entry that shows different entities passes a key:
  `present(key = "article-${route.slug.value}") { ... }` (`compose-mvi-presenters`).
- Navigation is a callback given to the presenter (`onSignedIn`) or to the screen (`onOpen`).
  Presenters and screens never see the back stack.
- Imports: `androidx.navigation3.ui.NavDisplay`, `androidx.navigation3.runtime.{NavKey,
  entryProvider, rememberNavBackStack, rememberSaveableStateHolderNavEntryDecorator}`,
  `androidx.savedstate.serialization.SavedStateConfiguration`,
  `androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator`.
