# Wire types: shapes and placement

Read when creating a feature's wire types or deciding where a request, response or failure lives.

```
RegisterUserRequest(username: String, ...)   raw: what was typed          @Serializable
Registration(request)                        one InvalidRequest, or
Registration(username: Username, ...)        validated: what functions take   not serializable
...
UserResponse(id: UserId, username: Username) typed: built by the server   @Serializable
UserConflict.UsernameTaken(username) typed failure                @Serializable
```

All of one feature's wire types live in `api/src/<root>/api/<feature>/<Feature>s.kt`, next to its
values (`validated-values`). Split by responsibility when declarations become difficult to navigate.
Common code only: no `java.*`; timestamps are `kotlin.time.Instant`, which kotlinx.serialization
handles with no extra dependency.
