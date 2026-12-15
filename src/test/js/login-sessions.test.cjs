const { test } = require("node:test");
const assert = require("node:assert/strict");
const { readFileSync } = require("node:fs");
const vm = require("node:vm");
function browser(role, fetch, confirm = () => false) {
    const elements = new Map();
    const element = key => {
        if (!elements.has(key)) elements.set(key, { innerHTML: "", textContent: "", hidden: false, lastChild: {},
            classList: { add() {} }, focus() {}, addEventListener() {}, querySelectorAll: () => [] });
        return elements.get(key);
    };
    const context = vm.createContext({ fetch: fetch || (async () => { throw new Error("Unexpected API call"); }), Headers, URLSearchParams, setTimeout, clearTimeout,
        location: { hash: "#/login-sessions" }, window: { addEventListener() {}, confirm },
        document: { querySelector: element, querySelectorAll: () => [], createElement: () => ({ remove() {} }) } });
    element("#toast-region").append = () => {};
    vm.runInContext(readFileSync("src/main/resources/static/assets/app.js", "utf8").replace(/    initialize\(\);\s*\}\)\(\);\s*$/, `
        globalThis.monitor = { state, loginSessionsView, revokeLoginSession, loginAlert };
    })();`), context);
    context.monitor.state.user = role ? { role, id: "admin", displayName: "Admin", studentCode: "ADMIN001" } : null;
    context.monitor.state.csrf = { headerName: "X-XSRF-TOKEN", token: "csrf" };
    return { ...context.monitor, context, element };
}
const json = payload => ({ status: 200, ok: true, headers: new Headers({ "content-type": "application/json" }), json: async () => payload });
test("non-admins cannot load the login monitor or revoke sessions", async () => {
    const app = browser("USER"); await app.loginSessionsView("someone-else"); await app.revokeLoginSession("someone-else", "public-session-id", false, 0);
    assert.match(app.element("#app-main").innerHTML, /Không có quyền truy cập/);
});
test("multiple retained sessions and recently active browsers have different warnings", () => {
    const app = browser("ADMIN");
    assert.match(app.loginAlert({ activeSessions: 2, recentBrowsers: 1 }), /Nhiều phiên còn hạn/);
    assert.match(app.loginAlert({ activeSessions: 2, recentBrowsers: 2 }), /Nhiều trình duyệt vừa hoạt động/);
});
test("admin detail shows session metadata, marks current sessions, and escapes User-Agent", async () => {
    const app = browser("ADMIN", async () => json({ account: { userId: "student", displayName: "Student", studentCode: "B001", activeSessions: 2,
        activeBrowsers: 2, recentBrowsers: 2, distinctIps: 1 }, sessions: { content: [{ id: "public-id", clientLabel: "Chrome · Windows",
        userAgent: '<img src=x onerror="bad()">', browserReference: "abcd1234", state: "ACTIVE", current: true, firstIp: "203.0.113.5", lastIp: "203.0.113.5" }],
        recentWindowSeconds: 900, page: 0, size: 25, totalElements: 1 } }));
    await app.loginSessionsView("student"); const html = app.element("#login-sessions-content").innerHTML;
    assert.match(html, /Chrome/); assert.match(html, /203.0.113.5/); assert.match(html, /Phiên admin hiện tại/);
    assert.match(html, /data-revoke-login="public-id"/); assert.doesNotMatch(html, /<img /);
});
test("revoke requires confirmation and warns before revoking the current admin session", async () => {
    let prompt = ""; let calls = 0;
    const app = browser("ADMIN", async (path, options) => { calls++; assert.equal(options.method, "DELETE"); return { status: 204 }; }, value => { prompt = value; return false; });
    await app.revokeLoginSession("admin", "public-id", true, 0);
    assert.equal(calls, 0); assert.match(prompt, /phiên admin/);
});
