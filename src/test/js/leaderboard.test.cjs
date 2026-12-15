const { test } = require("node:test");
const assert = require("node:assert/strict");
const { readFileSync } = require("node:fs");
const vm = require("node:vm");

function browser(role, fetch = async () => { throw new Error("Unexpected API call"); }) {
    const elements = new Map();
    const element = selector => {
        if (!elements.has(selector)) elements.set(selector, {
            innerHTML: "", textContent: "", hidden: false, lastChild: {},
            classList: { add() {} }, focus() {}, addEventListener() {}, querySelectorAll: () => [],
        });
        return elements.get(selector);
    };
    const context = vm.createContext({ fetch, Headers, URLSearchParams, setTimeout, clearTimeout,
        location: { hash: "#/leaderboards/practice" }, window: { addEventListener() {} },
        document: { querySelector: element, querySelectorAll: () => [] } });
    const source = readFileSync("src/main/resources/static/assets/app.js", "utf8")
        .replace(/    initialize\(\);\s*\}\)\(\);\s*$/, `
        globalThis.lb = { state, renderSession, leaderboardView, practiceUserStatsView, practiceBoardMarkup, contestBoardMarkup, leaderboardPager };
    })();`);
    vm.runInContext(source, context);
    context.lb.state.user = role ? { role, displayName: "Test User", studentCode: "TEST" } : null;
    return { ...context.lb, element, context };
}
const json = payload => ({ status: 200, ok: true, headers: new Headers({ "content-type": "application/json" }), json: async () => payload });

test("leaderboard navigation is hidden for guests/students and visible for admins", () => {
    for (const role of [null, "USER", "ADMIN"]) {
        const app = browser(role); app.renderSession();
        assert.equal(app.element("#leaderboard-nav").hidden, role !== "ADMIN");
    }
});
test("direct leaderboard and user-stat routes do not fetch data for non-admins", async () => {
    const app = browser("USER");
    await app.leaderboardView("practice");
    assert.match(app.element("#app-main").innerHTML, /Không có quyền truy cập/);
    await app.leaderboardView("contests", "123");
    await app.practiceUserStatsView("another-user-id");
    assert.match(app.element("#app-main").innerHTML, /Không có quyền truy cập/);
});
test("practice rows link to user statistics, preserve server ranks, and escape names", () => {
    const app = browser("ADMIN");
    const html = app.practiceBoardMarkup({ content: [{ rank: 7, userId: "abc", displayName: '<img src=x onerror="bad()">', studentCode: "B001",
        solvedCount: 3, attemptedCount: 4, submissions: 10, acceptedSubmissions: 5 }], page: 0, size: 25, totalElements: 1 });
    assert.match(html, /#\/leaderboards\/users\/abc/);
    assert.match(html, /leaderboard-rank">7</);
    assert.match(html, /50.0%/);
    assert.doesNotMatch(html, /<img /);
});
test("admin user-stat view shows the solved question list and breakdowns", async () => {
    const requests = [];
    const app = browser("ADMIN", async path => {
        requests.push(path);
        return json({ user: { rank: 2, displayName: "Alice", studentCode: "B001", solvedCount: 1, attemptedCount: 2, submissions: 3, acceptedSubmissions: 1 },
            protocols: [{ label: "TCP_DATA", solvedCount: 1 }], levels: [{ label: "EASY", solvedCount: 1 }],
            solvedQuestions: { content: [{ alias: "Q1001", title: "Solved question", protocolType: "TCP_DATA", level: "EASY", submissions: 3 }], page: 0, size: 25, totalElements: 1 } });
    });
    await app.leaderboardView("users", "alice-id");
    assert.equal(requests.length, 1);
    assert.match(requests[0], /\/admin\/leaderboards\/practice\/users\/alice-id/);
    const html = app.element("#leaderboard-user-stats").innerHTML;
    assert.match(html, /Alice/); assert.match(html, /Q1001/); assert.match(html, /Theo giao thức/); assert.match(html, /TCP_DATA/);
});
test("contest standings render scores, per-problem results, and no user drill-down links", () => {
    const app = browser("ADMIN");
    const html = app.contestBoardMarkup({ contest: { title: "Contest", participantCount: 1, active: true }, standings: {
        content: [{ rank: 1, displayName: "Alice", studentCode: "B001", score: 10, totalPoints: 20, solvedCount: 1, penaltySeconds: 1800, state: "ACTIVE",
            problems: [{ position: 1, alias: "Q1001", title: "Problem", points: 10, submissions: 2, wrongAttempts: 1, acceptedAt: "2026-12-15T10:00:00Z" }] }], page: 0, size: 25, totalElements: 1 } });
    assert.match(html, /10\/20/); assert.match(html, /30:00/); assert.match(html, /AC \(\+1\)/);
    assert.doesNotMatch(html, /#\/leaderboards\/users\//);
});
