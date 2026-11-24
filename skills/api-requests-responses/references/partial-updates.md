# Partial updates (keep, set, clear)

Read when writing an update request: `T? = null` for keep/set, or `Update<T>?` where a field can also be cleared.

For a partial update of non-nullable fields, `T? = null` means "keep". For fields that can
also be cleared, use `Update<T>? = null`; ordinary optional values still use `T?`.

```kotlin
@Serializable
data class UpdateArticleRequest(val title: String? = null, val body: String? = null)

value class ArticleChanges private constructor(val title: Title?, val body: String?) {
  companion {
    context(_: Raise<InvalidRequest>)
    operator fun invoke(request: UpdateArticleRequest): ArticleChanges = validateRequest {
      val title by accumulating { request.title?.let { Title(it) } }
      ArticleChanges(title, request.body)
    }
  }
}
```

For a nullable field, copy [assets/Update.kt](../assets/Update.kt) into `api`. It declares
`Update.Value<A : Any>(value)` and `Update.Clear`, plus a property serializer that preserves
existing JSON. The branches of the `when` are unqualified (`Clear`, `is Value`): the subject's type
supplies the names. Where a same-named type is imported or declared in the file, keep the qualifier. The sealed type itself is not serialized with a discriminator.

```kotlin
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class UpdateProfileRequest(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  @Serializable(with = UpdateSerializer::class)
  val bio: Update<String>? = null,
)

@JvmInline
value class ProfileChanges private constructor(val bio: Update<Bio>?) {
  companion {
    context(_: Raise<InvalidRequest>)
    operator fun invoke(request: UpdateProfileRequest): ProfileChanges = validateRequest {
      val bio by accumulating {
        when (val change = request.bio) {
          null -> null
          Clear -> Update.Clear
          is Value -> Update.Value(Bio(change.value))
        }
      }
      ProfileChanges(bio)
    }
  }
}
```

| Request JSON | Meaning |
|---|---|
| `{}` | unchanged (`null` in Kotlin) |
| `{"bio":null}` | clear (`Update.Clear`) |
| `{"bio":"hello"}` | replace (`Update.Value("hello")`) |

Use `explicitNulls = true` and `encodeDefaults = false` on both client and server. The custom
serializer handles the nullable property itself: a present JSON null becomes `Clear`; omission
uses the property's default null without calling the serializer. `EncodeDefault.NEVER` keeps an
unchanged field omitted even if another caller enables default encoding. Do not wrap this
serializer with `.nullable()`, which would collapse explicit JSON null to unchanged. It is a
property serializer, not a serializer for arbitrary lists of update commands.

No `type` field crosses the wire. `A : Any` excludes `Value(null)` in Kotlin; JSON null always
means clear. Pin omission/null/value round trips in the verification fixture when changing this.

For the database update, branch on the command: `null` does not assign a column, `Clear` assigns
SQL null, and `Value` assigns its typed value. If every change is absent, return the unchanged
entity without issuing an empty update. Test all three commands through serialization, validation
and persistence; reject a wrong JSON value type and validate present values normally.
Use this type only where clearing is meaningful. Non-nullable fields retain `T? = null` for keep/set.
