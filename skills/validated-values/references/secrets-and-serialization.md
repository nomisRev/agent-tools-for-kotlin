# Secrets and serialization

Applies when defining a password or other secret, deciding what a request may carry, or using a value outside a request.

## A secret

```kotlin
@JvmInline
value class Password private constructor(private val value: String) {
  fun reveal(): String = value
  override fun toString(): String = "Password(*****)"

  companion {
    context(_: Raise<InvalidField>)
    operator fun invoke(value: String): Password = validate("password") {
      Password(value.notBlank().minSize(8).maxSize(100))
    }
  }
}
```

Not `@Serializable`, the property is private, and `toString` does not print it.

## Serialization does not validate

A serializable value class is written as its bare primitive: `Username` as `"ada"`, `UserId` as
`7`. Reading one calls the private constructor directly:
`Json.decodeFromString(Username.serializer(), "\"   \"")` returns a `Username` holding three spaces
(generated serializers bypass `invoke`; not run in this harness).

So a typed value is trustworthy in a response, because the server built it through the rule, and
never in a request. Requests carry raw strings; see `api-requests-responses`.

## Using a value outside a request

```kotlin
recover({ Username(input) }) { invalid: InvalidField -> … }   // e.g. for one form field
stored { Username(row) }                   // server: a stored value that fails is a bug (exposed-tables)
```
