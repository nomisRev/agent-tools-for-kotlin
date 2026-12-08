# Accessibility

Applies when you add semantics, content descriptions, touch targets, theming or user-visible strings.


- An image or icon that conveys meaning has a `contentDescription`; a decorative one passes
  `null`.
- A clickable element has a label (its text, or `onClickLabel`) and a touch target of at least
  48 dp.
- Group what is read as one thing with `Modifier.semantics(mergeDescendants = true) { }`; rows
  that are clickable merge by themselves.
- Mark section titles with `Modifier.semantics { heading() }`.
- State that changes without a visible label (selected, expanded, error) is set in semantics
  (`stateDescription`, `error("...")`), or shown as text. An error shown only by colour is not
  accessible; the form fields in `compose-mvi-presenters` put the message in `supportingText`.
- Announce changes that happen away from the focus (a failed submit) with
  `liveRegion = LiveRegionMode.Polite`.
- Semantics are also what UI tests find nodes by; a screen that is hard to test is usually hard
  to use with a screen reader.

## Text and theming

- Use theme colours, typography and shapes. Give repeated spacing/sizing values shared names;
  ordinary layout dimensions can remain local.
- User-visible strings in one place per screen, ready to move to Compose resources (not set up in
  this project yet).
