# Use cases

Read when writing a top-level use case, composing one feature's use case with another's, or splitting slow work from a transaction.

```kotlin
// users/Users.kt
context(_: Transaction, _: Raise<RegistrationConflict>)
fun register(registration: Registration, password: PasswordHash, now: Instant): User {
  UserTable.conflictOf(registration)?.let { raise(it) }
  return UserTable.insert(registration, password, now)
}

context(persistence: Persistence, hasher: PasswordHasher, _: Raise<WrongCredentials>)
suspend fun authenticate(credentials: SignIn): User {
  val stored = persistence.transact { UserTable.findWithPassword(credentials.username) }
  val matches = hasher.matches(credentials.password, stored?.password)   // also when null: same cost
  if (stored == null || !matches) raise(WrongCredentials)
  return stored.user
}

// articles/Articles.kt
context(_: Transaction)
fun publish(author: UserId, new: NewArticle, now: Instant): Article {
  val slug = Slug(Uuid.random().toString()) // unique index remains authoritative
  ArticleTable.insert(author, slug, new, now)
  return checkNotNull(ArticleTable.findBySlug(slug, viewer = author)) { "Article $slug was just inserted" }
}

context(_: Transaction, _: Raise<ArticleMissing>)
fun article(slug: Slug, viewer: UserId?): Article =
  ensureNotNull(ArticleTable.findBySlug(slug, viewer)) { ArticleMissing(slug) }
```

`register` and `authenticate` are Tally's (`server/src/tally/users/Users.kt`); the failures they
raise are declared in `api` ([entities and errors](entities-and-errors.md)).

A use case:

- is a top-level function in `<Feature>s.kt`, named for what the user does (`register`, `publish`,
  `edit`, `favorite`);
- has `context(_: Transaction)` when it touches the database, and never opens a transaction;
- takes the caller's identity as a parameter (`author: UserId`), validated requests from the
  `api` module, and data a collaborator produced (`password: PasswordHash`). A use case that runs
  inside the caller's transaction declares `Transaction` and no collaborator. One that must work
  outside a transaction (`authenticate` compares the hash after reading it) or across several
  (`settleDueListings`) declares `context(persistence: Persistence)` instead and opens them itself;
- takes the time as a value (`now: Instant`); the route reads the clock once;
- does not share a name and parameter list with a path helper (`spine-endpoints`): a use case
  `listing(id)` cannot coexist with the helper `listing(id)`, so Gavel's is `viewListing`;
- discards a result on purpose with `val _ = ...` (`val _ = currentUser(bidder)` in `placeBid`:
  called for its raise); an unused result is a compile error (`arrow-typed-errors`);
- is not `suspend` when it only talks to the database: JDBC blocks, and the transaction block is
  not a suspending one;
- returns an entity or a plain value, never a response type.

A use case with two failures declares both, as its endpoint does, and uses `raise` instead of
`ensure` (`arrow-typed-errors`):

```kotlin
context(_: Transaction, _: Raise<CommentOrArticleMissing>, _: Raise<NotTheAuthor>)
fun deleteComment(slug: Slug, id: CommentId, user: UserId) {
  val article = ArticleTable.findBySlug(slug, viewer = user) ?: raise(CommentOrArticleMissing.Article(slug))
  val comment =
    CommentTable.findById(id)?.takeIf { it.article == article.id } ?: raise(CommentOrArticleMissing.Comment(id))
  if (comment.authorId != user) raise(NotTheAuthor)
  CommentTable.delete(id)
}
```

A use case that calls another feature's use case declares that feature's failure as a further
context when its endpoint declares it too; do not wrap it in a type of your own.

When the returned entity holds data the input does not (the author's `Username`, counts), insert,
then read it back through the entity's one loading function, as `publish` does. `checkNotNull`
states that absence there is a bug, not a domain error.

A use case with nothing to add is not written. A route may call a table operation directly:
`persistence.transact { ArticleTable.list(filter, viewer) }`.

Use `kotlin.uuid.Uuid` for the opaque slug above. Human-readable slugs need an explicit
collision policy: a unique index and a retry of the whole transaction. Checking whether a slug is
free does not reserve it.

A use case that takes a lock or runs serializable needs a retry of the whole transaction; the
slice that writes the first one adds it (`exposed-queries`, `references/concurrent-changes.md`).

Keep slow or remote work out of the transaction. When a use case needs both, split it: fetch
first, open the transaction for the writes, publish afterwards. Password hashing is such work: it
is slow on purpose, so `PasswordHasher`'s functions suspend, which a transaction block cannot call.
The route hashes, then opens the transaction for `register`; `authenticate` reads the stored hash
in a transaction and compares after it.
