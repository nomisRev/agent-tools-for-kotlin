# Text fields and submission

Applies when a screen has text fields feeding a form that is submitted.

Use state-based fields so typing updates synchronously. The screen owns the editing buffer;
the presenter owns validation, request state and the last reported form. Field-edit events carry
one field, while `Submit` carries an atomic snapshot read directly from the buffers. This avoids
relying on an asynchronous `snapshotFlow` emission before a submit click.

```kotlin
val username = rememberTextFieldState(model.form.username)
val email = rememberTextFieldState(model.form.email)
val password = remember { TextFieldState() }
val latestSend by rememberUpdatedState(send)
LaunchedEffect(username) {
  snapshotFlow { username.text.toString() }.collect { latestSend(SignUpEvent.Username(it)) }
}
// Repeat the collector for email and password. Report the initial value too: it can be restored.
val status = model.status
val editable = status != SignUpModel.Status.Submitting
val submit = {
  latestSend(SignUpEvent.Submit(RegisterUserRequest(
    username.text.toString(), email.text.toString(), password.text.toString(),
  )))
}
Field(username, "Username", "username", status.errors("username"), editable, imeAction = ImeAction.Next)
// … email likewise; the last field's action is the button's lambda.
SecretField(password, "Password", "password", status.errors("password"), editable, imeAction = ImeAction.Done, onImeAction = submit)
Button(onClick = submit, enabled = editable, modifier = Modifier.fillMaxWidth().formSubmit()) { Text("Sign up") }
```

While submitting, the button is disabled and the fields are not: `Field` and `SecretField`
(`app/shared/src/gavel/app/ui/Form.kt`) take `editable` and undo edits while it is false. A
disabled or read-only text field gives up the keyboard, which would close on every submit. The
keyboard's type, its actions and keeping the button above it are in the `keyboard` reference of
`compose-resources-layout`.

Do not continuously copy the echoed model back into these buffers. For asynchronous prefill,
reset or switching records, define an explicit replacement revision and replace all buffers once
for that revision (`TextFieldState.edit { replace(0, length, newValue) }`). Do not apply an old
load response over a newer user edit. Initialize an edit form after its data loads, or give the
replacement an explicit conflict policy. Keep passwords out of saved state; use an unsaved
`remember { TextFieldState() }` for the password buffer rather than `rememberTextFieldState`.

Test immediate type-and-submit, reset, delayed prefill, record changes and recreation. The host
uses a bounded `Channel` with one consumer, so events emitted before collection starts are queued;
never put event contents (which can contain passwords) into overflow diagnostics.
