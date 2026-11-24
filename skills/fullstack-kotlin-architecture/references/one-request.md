# One request

Applies when tracing a call from the screen to the table, or checking the conventions shared by all modules.

## One request

```
screen    send(event)                           stateless composable
presenter Registration(request)                 same rules as the server, before sending   (api)
          client.request(endpoint, request)     typed call
            .handle({ failure }, ..., { ok })    one model state per declared failure
screen    Screen(model, send)                   shows the model
route    Registration(body)                     raw request -> validated request           (api)
         hasher.hash(...), clock.now()          what must not hold a connection
         persistence.transact { useCase(...) }  the transaction (context: Persistence)
         respond(result.toResponse())           entity -> response
use case context(_: Transaction, _: Raise<F>)   rules that need stored data or the caller; raises the
                                                 declared failure F (api); `now` is a parameter
table    UserTable.insert / findBy...           SQL, nothing else
```

## Shared conventions

`AGENTS.md` owns the cross-cutting rules. Packages are features in every module; domain values
are shared through `api`. Keep server entities separate from wire responses; a failure is one
type, in `api`.

- Top-level functions, and the four forms in SKILL.md for what a function needs. Named context
  parameters are on the server `Persistence`, `PasswordHasher`, `Tokens`, `Clock`, `LiveUpdates`;
  in the app `HttpClient` and `Clock`. They are passed by name in `Application.app`, in `App.kt`
  and in the test harness, which the compiler flag `-Xexplicit-context-arguments` allows; there
  is no `context(dependencies) { }` or `with(...)` wrapper.
- Waits and retries are Arrow `Schedule`s, not `delay` loops (`exposed-queries` `references/concurrent-changes.md`,
  `app/shared/src/gavel/app/listings/ListingDetailLive.kt`).
- One field is `@JvmInline value class`; several fields are a `value class` without `@JvmInline`
  (no `copy`, no `componentN`). A validated output is `value class X private constructor(...)` with
  a companion `invoke` that takes the raw input (`Registration(request)`); there is no
  `validated()` extension. `data class` stays for responses and models that need `copy`.
- A `when` over a sealed type or an enum has no `else`: list the ignored or shared cases,
  `A, B, is C -> ...`. `else` stays for a subject-less `when { }` and an open subject (an HTTP
  status, `Any`). Branches are written unqualified (`Loading, is Failed -> ...`) unless a
  same-named type is imported or declared in the file.
- Lists and sets are `[a, b]` where the expected type is known; `mapOf(a to b)` stays.
- A companion is written `companion { }`, also when it holds a property.
- An unused result is a compile error (`-Xreturn-value-checker=full`); discard on purpose with
  `val _ = call()`, or mark a function `@IgnorableReturnValue`.
