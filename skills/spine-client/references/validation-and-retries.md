# Validate before sending, timeouts and retries

Applies when validating a request before sending it, or choosing timeouts, retries and client ownership.

## Validate before sending

The validated type's companion `invoke` from the `api` module is the server's own check:

```kotlin
val request = RegisterUserRequest(name, email, password)
recover(
  {
    val _ = Registration(request)
    send(request)
  },
) { invalid: InvalidRequest -> SignUpState.Invalid(invalid.fields) } // same messages the server would send
```

Send the raw request, not the validated form; the server validates again. The validated value is
dropped by name (`val _ =`): with `-Xreturn-value-checker=full` an unused result, or one coerced
to `Unit` by a `recover({ Registration(request) }) { … }` expression, is an error. Name the error type on the
recovery lambda (`invalid: InvalidRequest`), since `recover` cannot infer it from a context
parameter. Still handle `InvalidRequest` from the server.

## Timeouts, retries and ownership

The asset configures request/connect/socket timeouts (30/10/30 seconds; 10 seconds for the
refresh request, against the server's 60-second grace: [configuration](configuration.md)) and preserves explicit JSON nulls for patch
fields. Treat these as initial bounds; tune for the endpoint. `attempt` handles offline/timeout,
undecodable 200 bodies, serialization failures and undeclared statuses without swallowing cancellation. Verify platform
engine exceptions, not just a synthetic `IOException` from MockEngine.

Retry reads only with a bounded policy: an Arrow `Schedule` passed as a parameter, with a bound
such as `doWhile` (`confirmPolicy` in `ListingDetailLive.kt`). Retry writes only when the operation is idempotent or
has a persisted idempotency key; a lost response can follow a successful commit (Gavel's bid
presenter, `app/shared/src/gavel/app/listings/ListingDetailPresenter.kt`, shows a per-intent key). A 401 is
retried once by the client itself, after refreshing the session ([configuration](configuration.md));
the `Unauthenticated` a presenter still receives is final: clear the session through the app callback. Close the app-owned client when its graph is disposed, and
close test clients in `finally`. Do not close the process-owned Android graph on activity rotation.
