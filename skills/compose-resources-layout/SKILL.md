---
name: compose-resources-layout
description: Add shared resources, localization, theming and adaptive layouts to a Compose Multiplatform app; verify keyboard, window and accessibility behavior.
---

# Resources and adaptive layouts

Verification scope: [evidence matrix](../../verification/EVIDENCE.md).

Written against: toolchain 0.14.0.

Use with `compose-app-modules` and `compose-ui-pitfalls`. The harness does not contain a resource
or platform-release fixture; compile and run each setup in the consuming application.

## Shared resources

Enable Compose resources using the pinned Kotlin Toolchain settings (`show settings` and its
documentation). Do not paste a Gradle plugin block into this project. Put shared strings, images,
fonts and plural resources in the toolchain's documented resource directory, then use generated
resource accessors. Verify one resource on every selected target before migrating all screens.

Use stable resource keys, parameterized strings and plurals instead of concatenating translated
fragments. Keep credentials and deployment configuration out of bundled resources. Give images
appropriate accessible labels; decorative images remain unlabelled.

## Theme and layout

Define theme colours, typography and shapes once; support light/dark modes when required.
Avoid hard-coded text colours that lose contrast. Keep ordinary dimensions local and promote
repeated spacing/size choices to shared values when they form a design convention.

Adapt to available window constraints rather than a platform name. A resizable desktop window
can be narrower than a tablet. Choose navigation/list-detail layouts by width, preserve selection
when layout changes, and constrain long text and images. Verify minimum sizes and large fonts.

Account for safe areas and system bars at the shell, and the keyboard where it obscures fields or
submit actions. Keep keyboard focus order, IME actions and hardware-keyboard navigation usable.
Avoid applying insets twice. Form editing and submit snapshots follow `compose-mvi-presenters`.

## Read when

| When you are … | Read |
|---|---|
| choosing a field's keyboard, making its action button or Enter submit, or keeping a submit button above the keyboard | [keyboard](references/keyboard.md) |

## Verification

Check the running app at compact and expanded widths, light/dark themes, large text and a long
translation. Verify clipping, scrolling, focus, touch targets and screen-reader semantics. Use
Android CLI for rotation and on-screen keyboard; desktop tests cannot establish those behaviors.
If iOS is shipped, repeat safe-area/keyboard checks in its host application. Keep deterministic
behavior in UI tests and use screenshots to inspect layout rather than relying only on node text.

References: [Compose resources](https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-multiplatform-resources.html)
and the pinned [toolchain settings](https://kotlin-toolchain.org/0.14/).
