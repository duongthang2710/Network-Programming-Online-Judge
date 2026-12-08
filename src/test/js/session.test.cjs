const { test } = require("node:test");
const assert = require("node:assert/strict");
const { readFileSync } = require("node:fs");
const vm = require("node:vm");

function browser(fetch) {
    const elements = new Map();
    const element = selector => {
        if (!elements.has(selector)) elements.set(selector, {
            innerHTML: "", textContent: "", hidden: false, lastChild: {},
            classList: { add() {} }, focus() {}, addEventListener() {},
        });
        return elements.get(selector);
    };
    const context = vm.createContext({
        fetch, Headers, setTimeout, clearTimeout,
        location: { hash: "#/home" },
        window: { addEventListener() {} },
        document: { querySelector: element, querySelectorAll: () => [] },
    });
    const source = readFileSync("src/main/resources/static/assets/app.js", "utf8")
        .replace(/    initialize\(\);\s*\}\)\(\);\s*$/, `
        globalThis.sessionTest = { state, api, initialize, getStatus: () => authStatus };
    })();`);
    vm.runInContext(source, context);
    return { context, element, ...context.sessionTest };
}

const json = (status, payload) => ({ status, ok: status < 400,
    headers: new Headers({ "content-type": "application/json" }), json: async () => payload });
const user = { displayName: "Test Student", studentCode: "B23DCCN001", role: "USER" };

test("503 during startup shows retry instead of treating the session as expired; retry restores login", async () => {
    let unavailable = true;
    const app = browser(async path => {
        if (unavailable) return json(503, { code: "ACCOUNT_STATUS_UNAVAILABLE" });
        if (path.endsWith("/me")) return json(200, user);
        if (path.endsWith("/csrf")) return json(200, { headerName: "X-XSRF-TOKEN", token: "token" });
        return json(200, {});
    });
    await app.initialize();
    assert.equal(app.getStatus(), "unavailable");
    assert.equal(app.context.location.hash, "#/home");
    assert.match(app.element("#app-main").innerHTML, /retry-session/);
    assert.doesNotMatch(app.element("#session-actions").textContent, /^Đăng nhập$/);
    unavailable = false;
    await app.element("#retry-session").onclick();
    assert.equal(app.state.user.studentCode, user.studentCode);
    assert.equal(app.getStatus(), "ready");
});

test("network failure during startup also offers retry", async () => {
    const app = browser(async () => { throw new TypeError("Failed to fetch"); });
    await app.initialize();
    assert.equal(app.getStatus(), "unavailable");
    assert.equal(app.context.location.hash, "#/home");
    assert.match(app.element("#app-main").innerHTML, /retry-session/);
});

test("transient API errors preserve an already authenticated user", async () => {
    const app = browser(async () => json(503, { code: "ACCOUNT_STATUS_UNAVAILABLE" }));
    app.state.user = user;
    await assert.rejects(app.api("/api/v1/questions"));
    assert.equal(app.state.user, user);
    assert.equal(app.context.location.hash, "#/home");
});

for (const [status, code] of [[401, "AUTHENTICATION_REQUIRED"], [403, "ACCOUNT_NOT_APPROVED"]]) {
    test(`${code} clears authentication and redirects to login`, async () => {
        const app = browser(async () => json(status, { code }));
        app.state.user = user;
        await assert.rejects(app.api("/api/v1/questions"));
        assert.equal(app.state.user, null);
        assert.equal(app.context.location.hash, "#/login");
    });
}

test("invalid login credentials do not clear another authenticated session", async () => {
    const app = browser(async () => json(401, { code: "INVALID_CREDENTIALS" }));
    app.state.user = user;
    await assert.rejects(app.api("/api/v1/auth/login"));
    assert.equal(app.state.user, user);
});
