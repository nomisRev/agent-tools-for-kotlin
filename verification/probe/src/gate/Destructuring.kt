package conduit.gate

/**
 * Gate: the destructuring forms under `-Xname-based-destructuring=complete`. Compiling is the
 * proof.
 */
value class Stored(val user: String, val password: String)

data class Entry(val id: Int, val title: String)

/** Two results are a small value class with named properties, not a `Pair`. */
value class Counted(val name: String, val count: Int)

fun destructuringForms(
  stored: Stored,
  entry: Entry,
  counted: List<Counted>,
  counts: Map<String, Int>,
  pair: Pair<String, Int>,
  match: MatchResult,
): String {
  // By name: the variable names are property names; any subset, any order.
  val (user, password) = stored
  val (title) = entry
  // By name, renamed: new = property.
  val (label = title, number = id) = entry
  var out = "$user$password$title$label$number"
  for ((name, count) in counted) out += "$name$count"
  out += counted.map { (count, name) -> "$name$count" }
  // Library types with named properties are destructured by name too: Map.Entry (key, value), Pair
  // (first, second).
  for ((key, value) in counts) out += "$key$value"
  for ((word = key, times = value) in counts) out += "$word$times"
  out += counts.map { (key, value) -> "$key$value" }
  val (first, second) = pair
  // By position, in brackets: only what has no named properties to go by, such as regex groups.
  val [euros, cents] = match.destructured
  return out + first + second + euros + cents
}
