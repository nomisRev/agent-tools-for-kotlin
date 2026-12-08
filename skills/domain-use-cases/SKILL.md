---
name: domain-use-cases
description: Write server entities and top-level use cases that raise the failures declared in api, with explicit transactions, collaborators and authorization.
---

# Domain and use cases

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: arrow 2.3.0, exposed 1.6.0.

Values (`Username`, `UserId`, `Slug`), validated requests (`Registration`, `NewArticle`) and the
failures a client is told (`RegistrationConflict`, `ArticleMissing`) come from the `api` module. The server
adds what only it knows: entities, and the rules that need stored data or the caller's identity.

```
server/src/conduit/articles/
  Article.kt         # entity
  ArticleTable.kt    # tables and their operations   (exposed-tables)
  Articles.kt        # use cases
  ArticleRoutes.kt   # routes, toResponse            (spine-routes)
```

## Rules

- An entity is never serialized; the response is a separate type in `api`.
- A use case raises the failure its endpoint declares, from `api`. A server-only error type exists
  only when it really differs; failures carry values, not messages.
- A function declares the narrowest failure it can raise.
- A use case is a top-level function in `<Feature>s.kt`. Inside the caller's transaction it has
  `context(_: Transaction)` and opens none; it takes identity and time (`now`) as parameters, and
  returns an entity or plain value, never a response.
- Keep slow or remote work (password hashing) out of the transaction: the route does it, or a
  use case that takes `persistence` and the collaborator as named context parameters and opens
  its own transaction around the database part (`authenticate`).
- Authorisation is a use case's check that raises the endpoint's failure: existence first, then
  permission.
- What a function needs reaches it in one of the four forms in `fullstack-kotlin-architecture`.

## Read when

| When you are … | Read |
|---|---|
| adding an entity, or deciding where a failure type lives | [entities and errors](references/entities-and-errors.md) |
| writing a use case, calling another feature's use case, or splitting slow work from the transaction | [use cases](references/use-cases.md) |
| checking ownership or permission, or handling a deleted user's token | [authorisation](references/authorisation.md) |
| adding a collaborator like `PasswordHasher`, or choosing a sealed result over `T?` | [collaborators](references/collaborators.md) |
