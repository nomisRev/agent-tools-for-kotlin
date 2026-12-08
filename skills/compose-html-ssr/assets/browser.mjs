import { chromium } from 'playwright-core';

/** Runs `test` in headless Chrome (the installed one), failing on any page error or console error. */
export async function withBrowser(test) {
    const browser = await chromium.launch({ channel: 'chrome', headless: true });
    const problems = [];
    const watch = page => {
        // A document answered with an error status (a form shown again with 422) is the check's to assert:
        // Chrome logs it as "Failed to load resource", which is not a problem of the page.
        const failedDocuments = new Set();
        page.on('response', response => {
            if (response.request().resourceType() === 'document' && response.status() >= 400) failedDocuments.add(response.url());
        });
        page.on('console', message => {
            if (message.type() !== 'error' && message.type() !== 'warning') return;
            if (message.text().startsWith('Failed to load resource') && failedDocuments.has(message.location().url)) return;
            problems.push(`${message.type()}: ${message.text()}`);
        });
        page.on('pageerror', error => problems.push(`pageerror: ${error}`));
        return page;
    };
    try {
        await test(browser, watch);
        if (problems.length > 0) throw new Error(`Browser reported problems:\n${problems.join('\n')}`);
    } finally {
        await browser.close();
    }
}

/**
 * Loads `url` with the browser bundle `script` held back, runs `beforeHydration` on the server-rendered page, then
 * lets the bundle load. Returns once it is loaded; hydration follows shortly after, so interact with `untilHydrated`.
 */
export async function gotoBeforeHydration(page, url, script, beforeHydration) {
    let release;
    const gate = new Promise(resolve => release = resolve);
    await page.route(`**/${script}`, async route => { await gate; await route.continue(); });
    // The held-back module script also holds back the load events
    await page.goto(url, { waitUntil: 'commit' });
    await beforeHydration();
    release();
    await page.waitForLoadState('networkidle');
}

/**
 * There is no event for the end of hydration: repeats `action` (a click on an island) until `effect` holds.
 * A click before hydration does nothing, so repeating it is safe as long as `action` is idempotent once it works.
 */
export async function untilHydrated(page, action, effect) {
    const deadline = Date.now() + 30000;
    while (true) {
        await action();
        try {
            await page.waitForFunction(effect, null, { timeout: 500 });
            return;
        } catch (error) {
            if (Date.now() > deadline) throw new Error(`Not hydrated after 30 s: ${error}`);
        }
    }
}
