# Running, testing and checking in a browser

Applies when building the bundle, starting the application, testing a page, or checking that an
island hydrates.

## The bundle

Copy [bundle](../assets/bundle) to `scripts/bundle` and add `/server/resources/static/` to
`.gitignore`. `./kotlin build -m browser -v release` writes `browser.mjs`, two helper modules and
`browser.wasm` to `build/tasks/_browser_buildWasmJsAppWasmJsRelease/`; the script copies them to
`server/resources/static/`, from where `staticResources("/", "static")` serves them.

- Measured for one small island: release 2.5 MB of Wasm, debug 6 MB. `scripts/bundle debug` exists
  for a faster build, not for a check.
- `tack.toml` holds `prepare = ["scripts/bundle"]` for the server: `tack stack up` and
  `tack stack restart server` build the bundle before the server starts. After changing an
  island or a page, restart the server; a running one keeps its classes and its bundle.
- The Wasm file's name is not a content hash, and plain `staticResources` sends no `Cache-Control`
  or ETag. Caching the bundle (the `cachedStaticResources` of the library's examples) and
  compressing pages in one write (`ByteArrayCompression`) were left out on purpose: add them when
  a slice measures the need.

## Server tests

A page is tested like an endpoint, through the test DSL (`ktor-endpoint-tests`), on its HTML:

```kotlin
tally("the island starts from the count of the request, in the markup and in its state") {
  val html = anonymous.get("/?clicks=5").bodyAsText()
  assertContains(html, "<output class=\"clicks\">5</output>")
  assertContains(
    html,
    "<script data-compose-hydration-state=\"escaped-text-v1\" data-compose-hydration-for=\"$HYDRATION_PROBE_ID\" type=\"text/plain\">5</script>",
  )
}
```

Assert the status, the content type (`text/html; charset=UTF-8`), what the document shows and the
island's serialised state. The tests do not need the bundle: `tack test server` runs without
`scripts/bundle`.

## Browser checks

Copy [browser](../assets/browser) to `scripts/browser`, and [browser.mjs](../assets/browser.mjs)
and [package.json](../assets/package.json) to `browser-checks/`; add
`/browser-checks/node_modules/` to `.gitignore`. A check is `browser-checks/<name>.mjs`, run with
`scripts/browser <name>` against the running server. It needs node and an installed Google Chrome;
`playwright-core` is installed on the first run and downloads no browser.

```js
// browser-checks/home.mjs
import assert from 'node:assert/strict';
import { gotoBeforeHydration, untilHydrated, withBrowser } from './browser.mjs';

const base = process.argv[2];

await withBrowser(async (browser, watch) => {
    const page = watch(await browser.newPage());
    const output = page.locator('output');
    const button = page.getByRole('button', { name: 'Count a click' });
    await gotoBeforeHydration(page, `${base}/?clicks=5`, 'browser.mjs', async () => {
        await output.waitFor();
        assert.equal(await output.textContent(), '5');
        await output.evaluate(element => element.dataset.ssr = '1');
    });
    await untilHydrated(page,
        async () => { if (await output.textContent() === '5') await button.click(); },
        () => document.querySelector('output').textContent !== '5');
    await button.click();
    await page.waitForFunction(() => document.querySelector('output').textContent === '7');
    assert.equal(await output.getAttribute('data-ssr'), '1', 'hydration replaced the server-rendered node');
});
console.log('home: OK');
```

- `gotoBeforeHydration` holds the bundle back, so the callback sees the page as the server sent
  it. Mark a node there and find the mark afterwards: hydration kept the node.
- There is no event for "hydrated". `untilHydrated` repeats an action that does nothing before
  hydration until its effect shows; make that action safe to repeat.
- `withBrowser` fails the check on any error or warning the page logs, so a hydration mismatch is
  a failure and not a line in a console nobody reads. A document answered with an error status
  (a form shown again with 422 or 401) is the one exception: Chrome logs it as "Failed to load
  resource", and the check asserts that page itself.
- Find nodes by role and name (`getByRole('button', { name: … })`), as a user does.
- A check is evidence for the change just made. Keep it in `browser-checks/` when the flow is one
  the application must keep; its log goes to `verification/evidence/<date>-<what>/`.
