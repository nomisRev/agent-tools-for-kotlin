# Authorisation

Read when a use case must check that the caller may act on stored data (ownership, permission, user still exists).

"May this user do this?" is a rule about stored data, so it is a use case's check, raising the
failure the endpoint declares for it:

```kotlin
context(_: Transaction, _: Raise<ArticleMissing>, _: Raise<NotTheAuthor>)
fun edit(slug: Slug, editor: UserId, changes: ArticleChanges): Article {
  val article = ownArticle(slug, editor)
  ArticleTable.update(article.id, changes)
  return article(slug, editor)
}

context(_: Transaction, _: Raise<ArticleMissing>, _: Raise<NotTheAuthor>)
fun delete(slug: Slug, user: UserId) {
  ArticleTable.delete(ownArticle(slug, user).id)
}

context(_: Transaction, _: Raise<ArticleMissing>, _: Raise<NotTheAuthor>)
private fun ownArticle(slug: Slug, user: UserId): Article {
  val article = article(slug, user)
  if (article.authorId != user) raise(NotTheAuthor)
  return article
}
```

- Check existence first, then permission: a missing article is `ArticleMissing` for everyone.
- With two `Raise` contexts `ensure` does not compile; write `if (...) raise(...)`
  (`arrow-typed-errors`).
- When two or more use cases need the check, one private function holds it.
- The token says who is calling, not that the user still exists. A use case that reads the caller
  loads it and raises `Unauthenticated` when it is gone. A write that only stores the caller's id
  (`publish`) relies on the foreign key; once the application can delete users, such writes must
  load the user first, or a deleted user's token answers 500.
