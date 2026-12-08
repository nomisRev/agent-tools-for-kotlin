# Structure

Applies when you write or split a composable, choose its parameters, or consider a CompositionLocal.


- A composable that draws is a noun in `PascalCase` (`ArticleCard`); it returns `Unit` and takes
  `modifier: Modifier = Modifier` as its first optional parameter, applied to its root only.
- A composable that returns a value is lower-case (`feedPresenter`, `rememberX`).
- Offer content through slots (`title: @Composable () -> Unit`) instead of a growing list of
  flags and strings.
- Extract a composable when it has a name, is reused, or isolates state that changes often. Do
  not extract only to shorten a function.
- A list of more than five or six parameters usually wants a slot or a small immutable
  parameter type.
- `CompositionLocal` is for things almost every composable reads (theme, density). Never for
  dependencies or screen data; pass those as parameters.
