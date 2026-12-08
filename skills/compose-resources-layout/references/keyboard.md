# The on-screen keyboard and a form's submit control

Applies when a text field needs a particular keyboard, when the keyboard's action button or Enter
should move on or submit, when the keyboard covers the submit button, or when the keyboard closes
after a submit.

The working code is `FormColumn`, `Field` and `SecretField` in `app/shared/src/gavel/app/ui/Form.kt`
and the scrolling behind them in `app/shared/src/gavel/app/ui/SubmitInView.kt`. Every form uses
them: `SellScreen` in `listings/Sell.kt` is the one to copy, `BidFields` in
`listings/ListingDetailScreen.kt` the one-field case. Tests in `app/shared/test@jvm/`: `SellFieldsTest.kt`,
`EditFieldsTest.kt`, `BidFieldsTest.kt` for the actions and states, `FormColumnTest.kt` for the
scrolling; `app/shared/test/SubmitInViewTest.kt` for the rule.

## Keyboard type and action

`Field` passes `keyboardType`, `imeAction` and `onImeAction` to the state-based text field's
`keyboardOptions` and `onKeyboardAction`; `SecretField` takes the last two.

```kotlin
val submit = { latestSend(SellEvent.Submit(SellForm(title.text.toString(), /* … */))) }
Field(title, "Title", "title", errors["title"].orEmpty(), editable, imeAction = ImeAction.Next)
Field(description, "Description", "description", errors["description"].orEmpty(), editable, singleLine = false)
Field(
  price, "Starting price (€)", "price", errors["startingPrice"].orEmpty(), editable,
  keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done, onImeAction = submit,
)
Button(onClick = submit, enabled = editable, modifier = Modifier.fillMaxWidth().formSubmit()) { Text("Put up for auction") }
```

- A single-line field that is not the last: `ImeAction.Next` and no `onImeAction`. The default
  action moves focus to the next field.
- The last field, when the form has one clear submit: `ImeAction.Done` and the lambda the button
  calls. A handler that does not call the lambda it is given (`performDefaultAction`) replaces the
  default: `Done` then no longer hides the keyboard by itself.
- A multi-line field keeps the line-break key: no action. Focus leaves it by a tap; on a hardware
  keyboard Tab is a tab character there, not a focus move. A form whose last field is multi-line
  (`ProfileFields`) is submitted by its button only.
- `KeyboardType.Decimal` for an amount, `Email`, `Number`, `Phone` likewise. It is a request to
  the keyboard, not validation: a hardware keyboard, paste and desktop still deliver any text, so
  the presenter parses and validates every amount.
- In a single-line field, Enter on a hardware keyboard runs the same action. That is the desktop
  behaviour and what `tack device key enter` sends.

## One path for the button, the action and Enter

Hoist one lambda that reads the buffers and sends the submit event; give it to the button and to
the last field. Inline copies drift apart. When the button has a condition of its own, the lambda
carries it, so the action cannot do what the button cannot:

```kotlin
val canSave = editable && model.hasChanges && status != EditListingModel.Loaded.Status.Changed
val save = { if (canSave) latestSend(EditListingEvent.Save(/* … */)) }
```

The presenter still ignores a submit while one is in flight; the screen is not the guard.

## While submitting: not editable, never disabled

A text field that becomes disabled or read-only ends its input session: it loses the keyboard,
and a disabled one its focus too. A form that stays on screen after a submit (the bid form, the
profile, a refused sign-in) would close the keyboard every time. So the fields stay enabled and
`Field` takes `editable`:

```kotlin
private class Lock(private val locked: State<Boolean>) : InputTransformation {
  override fun TextFieldBuffer.transformInput() {
    if (locked.value) revertAllChanges()
  }
  fun unlessLocked(action: () -> Unit) = KeyboardActionHandler { if (!locked.value) action() }
}
```

- While not editable, typed, pasted and cut text is undone and `onImeAction` is not called; the
  button is disabled on the same condition. Focus and the keyboard stay.
- One `Lock` per field, remembered, reading the flag through `rememberUpdatedState`: the field's
  parameters do not change when submitting starts. What restarts the input session is a change of
  `enabled`, `readOnly`, the `TextFieldState` or the `keyboardOptions`.
- Measured: a bid placed with the action key leaves the keyboard shown and the field focused, and
  the action sent twice in a row makes one request.
- `editable = false` is for a state that ends (submitting, saving, placing). A form that will not
  be edited again must look it: `enabled = false`, which really disables the field. `SellScreen`
  passes it when the session ended, `EditFields` once saved, when the screen is about to close.

```kotlin
val editable = status != SellModel.Status.Submitting
val open = status != SellModel.Status.SignedOut
Field(title, "Title", "title", errors["title"].orEmpty(), editable, enabled = open, imeAction = ImeAction.Next)
Button(onClick = submit, enabled = editable && open, modifier = Modifier.fillMaxWidth().formSubmit()) { /* … */ }
```

## Keeping the submit control above the keyboard

Three parts make the room, each in one place:

1. The activity is edge-to-edge with `android:windowSoftInputMode="adjustResize"`; the keyboard
   then arrives in Compose as `WindowInsets.ime` and nothing resizes by itself.
2. The shell pads once: `Modifier.safeDrawingPadding()` on the `NavDisplay` in `App.kt`. Safe
   drawing includes the keyboard, so every screen's room ends at the keyboard's top edge. A screen
   adds no `imePadding()` of its own: the shell consumed that inset, a second one adds nothing, and
   on a screen outside such a shell it is the one place to add it.
3. The screen's content scrolls (`FormColumn`: `verticalScroll`), so what the keyboard leaves no
   room for can be reached. By themselves these promise little: the text field asks for its
   cursor line to be shown, not for the whole field, and nothing asks for the button.

`FormColumn` does the rest, for every form, from two marks: `Field` and `SecretField` report their
place and focus by themselves, and the screen puts `Modifier.formSubmit()` on its submit control.
While a field has focus and the keyboard is open, the form scrolls into `scrollPositions`:

- The focused field and the submit control both fit above the keyboard: both are shown whole,
  with the least movement.
- They do not both fit: the focused field wins, because the user must see what they type. It is
  shown whole at the top of the room, so as much as fits of what leads to the button is shown.
  The button is reached by scrolling, or the last field's action submits.
- The field alone is taller than the room: nothing moves; the text field keeps its cursor line
  in view.

```kotlin
snapshotFlow {
  val field = form.focused?.extent
  val room = scroll.viewportSize
  if (field == null || keyboard.getBottom(density) == 0) null else scrollPositions(field, form.submit, room)?.let { Wanted(it, room) }
}.collect { wanted ->
  val previous = before
  before = wanted
  aim = wanted?.positions
  when {
    wanted == null -> gliding?.cancel()
    gliding?.isActive == true || scroll.value in wanted.positions -> {}
    previous != null && previous.room != wanted.room && scroll.value in previous.positions ->
      scroll.scroll(priority) { scrollBy((scroll.value.coerceIn(wanted.positions.first, wanted.positions.last) - scroll.value).toFloat()) }
    else -> gliding = launch { scroll.glide { aim } }
  }
}
```

- Two ways of moving. The form was in its positions and the room changed (the keyboard, a frame at
  a time): it moves by what is missing with `scrollBy`, no animation, so it follows the keyboard
  exactly. Anything else (focus moved, a message moved the button, the keyboard began with the
  button far below): one glide, a spring that asks for its positions again on every frame.
- Not `collectLatest` with an animation per value: the keyboard changes the positions every
  frame, each new animation is cancelled after its first frame, and the form stands still until
  the keyboard has settled. Measured with the device's animations at a tenth of their speed
  (`adb shell settings put global animator_duration_scale 10`, screenshots in a loop): the bid
  form's button moves with the keyboard from the frame the keyboard reaches it; on Sell, from the
  price, the form starts with the keyboard and arrives one frame after it.
- Everything is read inside `snapshotFlow`, not in the composable: the keyboard's animation
  changes the room every frame, and reading it in composition would recompose the form each time.
- What the flow reads is everything that can move the button: the focused field, the room, and the
  places of the field and the button inside the scrolled content (`onGloballyPositioned`, relative
  to the content, so scrolling does not change them). A message or an error that appears between
  the field and the button moves the button, and the form follows.
- It answers changes, not positions: the user can scroll away, to the button for one, and is not
  pulled back. Measured on Sell with the title focused: three swipes, the button is above the
  keyboard, a tap on it creates the listing.
- The keyboard is a parameter, `FormColumn(keyboard = WindowInsets.ime)`. It reports the
  keyboard's height although the shell consumed the inset, and is only the gate: the room is the
  viewport. Without an on-screen keyboard (desktop, a hardware keyboard) it is 0 and nothing
  scrolls. A test passes `WindowInsets(bottom = 300.dp)`.
- The scrolling runs at `MutatePriority.UserInput`. At the default priority another scroll
  request on the same focus change cancels it and the form stops short (measured: 21 px,
  landscape, focus from the last field back to the first). At `UserInput` it
  ends in its position, and a drag by the user still takes over.
- Outside a `FormColumn` the two marks do nothing.

Measured at 1080x1920 (24 dp = 63 px; the room is 1111 px in portrait, 457 px in landscape):

| Form | Portrait | Landscape |
|---|---|---|
| sign-in, sign-up | both whole from every field | the last field: both whole; fields above it win |
| profile | both whole | bio: both whole; email wins |
| sell | price: both whole; title and description win | the field wins |
| edit listing | the field wins (from the price, 3 px of the button show) | the field wins |
| bid form | both whole, also with a message | both whole; with a message the field wins and 87 of the button's 125 px show |

## Checking it

- JVM (`tack test shared`): `performKeyInput { pressKey(Key.Enter) }` and `performImeAction()` on the
  last field's node, `performClick()` on the button, and assert the same event three times;
  `performImeAction()` on the first field, then `assertIsFocused()` on the second. For the
  submitting state, focus the field, switch the model, then `assertIsFocused()`,
  `performTextInput` followed by `assertTextContains` of the old text, and no event after the
  action. This covers desktop Enter: the hot-reload MCP server and `tack ui` send text and
  clicks, not keys.
- The scrolling on the JVM: `FormColumnTest` puts a `FormColumn(keyboard = WindowInsets(bottom = …))`
  with two fields and a `formSubmit()` button in a box of a fixed height, focuses the first field
  and compares `getUnclippedBoundsInRoot()` of the button and the field with the box: both inside
  when they fit, the field at the top and the button outside when they do not, nothing moved
  without a keyboard. It fails when `formSubmit()`, the field's `formField()` or
  `KeepSubmitInView` is taken out. The rule itself, `scrollPositions`, is a function and is
  tested as one.
- Device (`android-cli`): enter the form anew, `tack device tap <field>` from the first field
  to the last, each time `tack device keyboard` (`shown <top edge y>`) and `tack device tree`.
  The tree gives the visible part of a node's touch area: a button is whole above the keyboard
  when its bottom is not below the top edge and it has its height. That height is 126 px for a
  free button and 125 px for one whose layout ends exactly at the keyboard's edge: the touch area
  lies half a pixel off the layout and its lower half pixel is clipped. A field that won is whole
  with its top at the top of the room. Repeat after `tack device rotate landscape` (rotation
  drops focus: tap the field again), and on a form that stays, after an accepted and after a refused submit, with
  the message shown.
- Keys: `tack device key enter` is the action of the focused single-line field,
  `tack device focused` prints the tag that has focus afterwards. `adb shell input keyevent 66 66`
  sends the action twice in one call; the server log then shows one request.
- The keyboard that was asked for: `adb shell dumpsys input_method`, the first `inputType=` line.
  `0x2002` is a decimal number (`TYPE_CLASS_NUMBER | TYPE_NUMBER_FLAG_DECIMAL`); in
  `imeOptions=0x2000006` the 6 is `IME_ACTION_DONE`.
