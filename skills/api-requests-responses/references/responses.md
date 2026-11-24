# Responses

Read when writing a response type or a list endpoint's response.

```kotlin
@Serializable
data class UserResponse(val id: UserId, val username: Username, val email: Email)

@Serializable
data class SessionResponse(val token: Token, val user: UserResponse)

@Serializable
data class ArticlesPage(val articles: List<ArticleResponse>, val total: Long)
```

- Typed values throughout. Wire form: `{"id":1,"username":"ada","email":"ada@example.com"}`.
- A response is not the server's entity. They may look alike; the response changes when clients
  need it to, the entity when the domain does. The server maps one to the other in its routes file.
- A list endpoint returns an object with the list and the total, never a bare array. A list that
  can grow without bound is paged (`spine-endpoints`, `exposed-queries`); a small list owned by one
  parent (the comments of an article) may be returned whole.
