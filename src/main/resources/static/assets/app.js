(() => {
    "use strict";

    const state = { user: null, csrf: null, catalog: null, system: null, examAccess: {}, filters: { page: 0, size: 20, keyword: "", protocolFamily: "", protocolType: "", level: "" } };
    let authStatus = "checking";
    const catalogProtocols = ["TCP_BYTE_RAW","TCP_DATA","TCP_CHARACTER","TCP_OBJECT","TCP_GZIP","TCP_NIO","UDP_DATA","UDP_STRING","UDP_OBJECT","RMI_BYTE","RMI_DATA","RMI_CHARACTER","RMI_OBJECT","WS_DATA","WS_CHARACTER","WS_OBJECT","SOAP_DATA","SOAP_CHARACTER","SOAP_OBJECT","REST_DATA","REST_CHARACTER","REST_OBJECT","REST_METHOD","REST_HEADER","REST_PATH","GRPC_DATA","GRPC_CHARACTER","GRPC_OBJECT","MIXED"];
    catalogProtocols.push("WEBSOCKET");
    const catalogFamilies = [...new Set(catalogProtocols.map(protocol => protocol.split("_", 1)[0]))];
    const main = document.querySelector("#app-main");
    const sessionActions = document.querySelector("#session-actions");
    const toastRegion = document.querySelector("#toast-region");
    let pollTimer = null;
    let catalogSearchTimer = null;
    let catalogRequestId = 0;
    let adminExamTemplates = [];
    let leaderboardRequestId = 0;
    let loginSessionsRequestId = 0;
    const loginSessionsFilters = { page: 0, keyword: "", onlyMultiple: false };
    const leaderboardFilters = { practice: { page: 0, keyword: "" }, contests: { page: 0, keyword: "", contestId: "" } };

    const escapeHtml = value => String(value ?? "").replace(/[&<>'"]/g, char => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", "'": "&#39;", '"': "&quot;"
    })[char]);

    async function api(path, options = {}) {
        const headers = new Headers(options.headers || {});
        if (options.body && !(options.body instanceof FormData)) headers.set("Content-Type", "application/json");
        if (options.method && !["GET", "HEAD"].includes(options.method.toUpperCase())) {
            if (!state.csrf) await loadCsrf();
            if (state.csrf) headers.set(state.csrf.headerName, state.csrf.token);
        }
        const response = await fetch(path, { credentials: "same-origin", ...options, headers });
        if (response.status === 204) return null;
        const contentType = response.headers.get("content-type") || "";
        const payload = contentType.includes("json") ? await response.json() : await response.text();
        if (!response.ok) {
            const error = new Error(payload.message || payload.detail || `Yêu cầu thất bại (${response.status})`);
            error.status = response.status;
            error.code = payload.code;
            if ((response.status === 401 && payload.code === "AUTHENTICATION_REQUIRED")
                    || payload.code === "ACCOUNT_NOT_APPROVED") {
                state.user = null; state.csrf = null; state.examAccess = {};
                authStatus = "ready";
                renderSession();
                if (path !== "/api/v1/auth/me") location.hash = "#/login";
            }
            throw error;
        }
        return payload;
    }

    async function loadCsrf() {
        try { state.csrf = await api("/api/v1/auth/csrf"); } catch (_) { state.csrf = null; }
    }

    function toast(message, type = "info") {
        const item = document.createElement("div");
        item.className = `toast ${type}`;
        item.textContent = message;
        toastRegion.append(item);
        setTimeout(() => item.remove(), 4200);
    }

    function route() {
        const hash = location.hash || "#/catalog";
        return hash.slice(2).split("/").filter(Boolean);
    }

    function setActiveNav(section) {
        document.querySelectorAll("[data-nav]").forEach(link => {
            if (link.dataset.nav === section) link.setAttribute("aria-current", "page");
            else link.removeAttribute("aria-current");
        });
    }

    function renderSession() {
        document.querySelector("#admin-nav").hidden = state.user?.role !== "ADMIN";
        document.querySelector("#leaderboard-nav").hidden = state.user?.role !== "ADMIN";
        if (!state.user && authStatus !== "ready") {
            sessionActions.textContent = authStatus === "checking" ? "Đang kiểm tra đăng nhập…" : "Chưa kiểm tra được phiên đăng nhập";
            return;
        }
        if (!state.user) {
            sessionActions.innerHTML = `<a class="button button-quiet" href="#/login">Đăng nhập</a>`;
            return;
        }
        const initial = escapeHtml(state.user.displayName.trim().charAt(0).toUpperCase());
        sessionActions.innerHTML = `<a class="user-chip" href="#/profile"><span class="avatar">${initial}</span><span><b>${escapeHtml(state.user.displayName)}</b><small>${escapeHtml(state.user.studentCode)}</small></span></a><button class="button button-quiet" id="logout-button">Thoát</button>`;
        document.querySelector("#logout-button").addEventListener("click", logout);
    }

    async function logout() {
        try {
            await api("/api/v1/auth/logout", { method: "POST" });
            state.user = null; state.csrf = null; state.examAccess = {}; renderSession();
            toast("Đã đăng xuất"); location.hash = "#/catalog";
        } catch (error) { toast(error.message, "error"); }
    }

    function homeView() {
        setActiveNav("");
        main.innerHTML = `<section class="hero"><div><p class="eyebrow">Network Programming · Online Judge</p><h1>Đừng chỉ đọc giao thức. Hãy gửi packet thật.</h1><p class="lede">Một phòng thực hành tập trung cho TCP, UDP, RMI, SOAP, REST và gRPC — tạo phiên, chạy client của bạn, nhận verdict ngay trên cùng một đường truyền.</p><div class="hero-actions"><a class="button button-primary" href="#/catalog">Mở danh sách bài</a><a class="button button-secondary" href="#/register">Tạo tài khoản</a></div></div><div class="protocol-board" aria-label="Mô phỏng đường đi của bài nộp"><header><span>LIVE TRACE / DEMO</span><span>TTL 05s</span></header><div class="packet-route"><span class="packet-node">CLIENT</span><i class="packet-wire"></i><span class="packet-node active">JUDGE</span><i class="packet-wire"></i><span class="packet-node">AC</span></div><div class="trace-log"><span>handshake: studentCode;qCode</span><span>challenge: protocol payload</span><span>verdict: accepted</span></div></div></section>`;
    }

    function authView(mode) {
        setActiveNav("");
        const register = mode === "register";
        main.innerHTML = `<section class="auth-layout"><div><p class="eyebrow">${register ? "Khởi tạo định danh" : "Mở phiên thực hành"}</p><h1>${register ? "Tạo tài khoản sinh viên." : "Tiếp tục đường truyền."}</h1><p class="lede">${register ? "Sau khi đăng ký, quản trị viên phải duyệt tài khoản trước khi bạn có thể xem ngân hàng đề." : "Chỉ tài khoản đã được quản trị viên duyệt mới có thể xem và làm bài."}</p><p class="auth-note">Mật khẩu chỉ dùng cho website. Client bài làm chỉ gửi mã sinh viên và qCode của bài.</p></div><form class="form-panel" id="auth-form"><h2>${register ? "Đăng ký" : "Đăng nhập"}</h2>${register ? `<div class="field"><label for="displayName">Tên hiển thị</label><input id="displayName" name="displayName" autocomplete="name" minlength="2" maxlength="100" required></div>` : ""}<div class="field"><label for="studentCode">Mã sinh viên</label><input id="studentCode" name="studentCode" autocomplete="username" pattern="[A-Za-z0-9]{6,30}" required><small>6–30 ký tự chữ hoặc số.</small></div><div class="field"><label for="password">Mật khẩu</label><input id="password" name="password" type="password" autocomplete="${register ? "new-password" : "current-password"}" minlength="8" maxlength="100" required></div><p class="form-error" id="form-error" role="alert"></p><div class="form-actions"><button class="button button-primary" type="submit">${register ? "Tạo tài khoản" : "Đăng nhập"}</button><a href="#/${register ? "login" : "register"}">${register ? "Đã có tài khoản" : "Đăng ký mới"}</a></div></form></section>`;
        document.querySelector("#auth-form").addEventListener("submit", event => submitAuth(event, register));
    }

    async function submitAuth(event, register) {
        event.preventDefault();
        const form = event.currentTarget;
        const button = form.querySelector("button");
        const errorNode = form.querySelector("#form-error");
        const data = Object.fromEntries(new FormData(form));
        button.disabled = true; errorNode.textContent = "";
        try {
            if (register) {
                await api("/api/v1/auth/register", { method: "POST", body: JSON.stringify(data) });
                toast("Đã đăng ký. Hãy chờ quản trị viên duyệt tài khoản.");
                location.hash = "#/login";
                return;
            }
            state.user = await api("/api/v1/auth/login", { method: "POST", body: JSON.stringify({ studentCode: data.studentCode, password: data.password }) });
            await loadCsrf(); renderSession(); toast("Đã đăng nhập");
            location.hash = "#/catalog";
        } catch (error) { errorNode.textContent = error.message; }
        finally { button.disabled = false; }
    }

    const prettyLevel = value => ({ EASY: "Dễ", MEDIUM: "Trung bình", HARD: "Khó" })[value] || value;
    const protocolTopic = protocol => {
        const [family, ...parts] = String(protocol || "").split("_");
        const names = { BYTE: "Byte", RAW: "Raw", DATA: "Data", CHARACTER: "Character", OBJECT: "Object", STRING: "String", GZIP: "GZIP", NIO: "NIO", METHOD: "Method", HEADER: "Header", PATH: "Path" };
        return `${family} ${parts.map(part => names[part] || part).join(" ")}`.trim();
    };

    async function catalogView() {
        setActiveNav("catalog");
        if (!state.user) { location.hash = "#/login"; return; }
        const selectedFamily = state.filters.protocolFamily || "";
        const availableProtocols = selectedFamily
            ? catalogProtocols.filter(protocol => protocol === selectedFamily || protocol.startsWith(`${selectedFamily}_`))
            : [];
        if (!selectedFamily) { state.filters.protocolType = ""; state.filters.level = ""; }
        if (!state.filters.protocolType) state.filters.level = "";
        const familyOptions = catalogFamilies.map(family => `<option value="${family}" ${selectedFamily === family ? "selected" : ""}>${family}</option>`).join("");
        const protocolOptions = availableProtocols.map(protocol => `<option value="${protocol}" ${state.filters.protocolType === protocol ? "selected" : ""}>${escapeHtml(protocolTopic(protocol))}</option>`).join("");
        const levelOptions = ["EASY", "MEDIUM", "HARD"].map(level => `<option value="${level}" ${state.filters.level === level ? "selected" : ""}>${prettyLevel(level)}</option>`).join("");
        main.innerHTML = `<section class="catalog-page"><div class="page-heading catalog-heading"><div><p class="eyebrow">239 bài · nhiều giao thức</p><h1>Ngân hàng bài tập</h1></div><p class="lede">Tìm bài theo nội dung hoặc thu hẹp lần lượt theo chủ đề, dạng dữ liệu và độ khó.</p></div><form class="catalog-toolbar" id="catalog-filter"><label class="catalog-search"><span>Tìm kiếm</span><input class="search-input" name="keyword" value="${escapeHtml(state.filters.keyword)}" placeholder="Tìm theo mã, tiêu đề hoặc nội dung…" autocomplete="off"></label><label><span>Chủ đề lớn</span><select name="protocolFamily"><option value="">Tất cả chủ đề lớn</option>${familyOptions}</select></label><label><span>Chủ đề con</span><select name="protocolType" ${selectedFamily ? "" : "disabled"}><option value="">${selectedFamily ? "Tất cả chủ đề con" : "Chọn chủ đề lớn trước"}</option>${protocolOptions}</select></label><label><span>Độ khó</span><select name="level" ${state.filters.protocolType ? "" : "disabled"}><option value="">${state.filters.protocolType ? "Tất cả mức độ khó" : "Chọn chủ đề con trước"}</option>${levelOptions}</select></label><div class="catalog-actions"><button class="button button-primary" type="submit">Tìm bài</button><button class="button button-quiet" id="clear-catalog-filter" type="button">Xóa lọc</button></div></form><p id="catalog-status" class="catalog-status" aria-live="polite">Đang tải dữ liệu…</p><div id="catalog-results" class="question-list"><div class="boot-state"><span class="packet-loader"></span></div></div></section>`;
        const form = document.querySelector("#catalog-filter");
        form.addEventListener("submit", event => { event.preventDefault(); applyCatalogFilters(form); });
        form.elements.keyword.addEventListener("input", () => {
            clearTimeout(catalogSearchTimer);
            state.filters.keyword = form.elements.keyword.value;
            state.filters.page = 0;
            catalogSearchTimer = setTimeout(loadCatalogResults, 280);
        });
        form.elements.protocolFamily.addEventListener("change", () => {
            state.filters = { ...state.filters, protocolFamily: form.elements.protocolFamily.value, protocolType: "", level: "", page: 0 };
            catalogView();
        });
        form.elements.protocolType.addEventListener("change", () => {
            state.filters = { ...state.filters, protocolType: form.elements.protocolType.value, level: "", page: 0 };
            catalogView();
        });
        form.elements.level.addEventListener("change", () => applyCatalogFilters(form));
        document.querySelector("#clear-catalog-filter").onclick = () => {
            state.filters = { page: 0, size: state.filters.size, keyword: "", protocolFamily: "", protocolType: "", level: "" };
            catalogView();
        };
        await loadCatalogResults();
    }

    function applyCatalogFilters(form) {
        state.filters = { ...state.filters, ...Object.fromEntries(new FormData(form)), page: 0 };
        loadCatalogResults();
    }

    async function loadCatalogResults() {
        const requestId = ++catalogRequestId;
        const query = new URLSearchParams();
        Object.entries(state.filters).forEach(([key, value]) => { if (value !== "" && value != null) query.set(key, value); });
        const target = document.querySelector("#catalog-results");
        const status = document.querySelector("#catalog-status");
        if (!target || !status) return;
        target.innerHTML = `<div class="catalog-loading"><span class="packet-loader"></span></div>`;
        status.textContent = "Đang tải dữ liệu…";
        try {
            const result = await api(`/api/v1/questions?${query}`);
            if (requestId !== catalogRequestId) return;
            state.catalog = result;
            renderCatalogResults();
        } catch (error) {
            if (requestId !== catalogRequestId) return;
            status.textContent = "Không tải được dữ liệu";
            target.innerHTML = `<div class="empty-state"><h3>Chưa tải được danh sách</h3><p>${escapeHtml(error.message)}</p><button class="button button-secondary" id="retry-catalog">Thử lại</button></div>`;
            document.querySelector("#retry-catalog").onclick = loadCatalogResults;
        }
    }

    function renderCatalogResults() {
        const result = state.catalog;
        const target = document.querySelector("#catalog-results");
        const status = document.querySelector("#catalog-status");
        status.textContent = `Hiển thị ${result.content.length} / ${result.totalElements} bài phù hợp`;
        if (!result.content.length) { target.innerHTML = `<div class="empty-state"><h3>Không có bài phù hợp</h3><p>Đổi từ khóa hoặc bỏ bớt bộ lọc để mở rộng kết quả.</p></div>`; return; }
        target.innerHTML = result.content.map(q => {
            const statusLabel = q.accepted ? ", đã hoàn thành" : q.attempted ? ", đã làm nhưng chưa Accepted" : "";
            const statusIcon = q.accepted
                ? `<span class="question-check" title="Đã hoàn thành" aria-hidden="true">✓</span>`
                : q.attempted
                    ? `<span class="question-rejected" title="Đã làm nhưng chưa Accepted" aria-hidden="true">×</span>`
                    : `<span class="question-open" aria-hidden="true">›</span>`;
            return `<a class="question-row" data-attempted="${q.attempted}" data-accepted="${q.accepted}" href="#/questions/${encodeURIComponent(q.alias)}" aria-label="${escapeHtml(q.title)}, ${escapeHtml(q.protocolType)}${statusLabel}"><code class="question-qcode">${escapeHtml(q.qCode)}</code><span class="protocol-tag" data-family="${escapeHtml(q.protocolType.split("_", 1)[0])}">${escapeHtml(q.protocolType)}</span><span class="question-title">${escapeHtml(q.title)}</span><span class="question-level">${escapeHtml(prettyLevel(q.level))}</span>${statusIcon}</a>`;
        }).join("") + `<div class="pagination"><span>Trang ${result.page + 1}/${Math.max(1, result.totalPages)} · ${result.totalElements} bài</span><div><button class="button button-secondary" data-page="${result.page - 1}" ${result.page <= 0 ? "disabled" : ""}>Trước</button><button class="button button-secondary" data-page="${result.page + 1}" ${result.page + 1 >= result.totalPages ? "disabled" : ""}>Sau</button></div></div>`;
        target.querySelectorAll("[data-page]").forEach(button => button.onclick = () => { state.filters.page = Number(button.dataset.page); loadCatalogResults(); window.scrollTo({ top: document.querySelector(".catalog-toolbar").offsetTop - 90, behavior: "smooth" }); });
    }

    function sanitizedStatement(html) {
        const doc = new DOMParser().parseFromString(String(html || ""), "text/html");
        doc.querySelectorAll("script,style,iframe,object,embed,form,link,meta").forEach(node => node.remove());
        doc.querySelectorAll("*").forEach(node => [...node.attributes].forEach(attribute => {
            const name = attribute.name.toLowerCase(); const value = attribute.value.trim().toLowerCase();
            const unsafeUrl = ["href", "src", "xlink:href"].includes(name)
                && (value.startsWith("javascript:") || value.startsWith("data:") && !value.startsWith("data:image/"));
            if (name.startsWith("on") || name === "style" || name === "srcdoc" || unsafeUrl) {
                node.removeAttribute(attribute.name);
            }
        }));
        return doc.body.innerHTML;
    }

    async function questionView(alias) {
        setActiveNav("catalog");
        if (!state.user) { location.hash = "#/login"; return; }
        main.innerHTML = `<section class="boot-state"><span class="packet-loader"></span><p>Đang đọc đề…</p></section>`;
        try {
            const q = await api(`/api/v1/questions/${encodeURIComponent(alias)}`);
            const access = await api(`/api/v1/questions/${encodeURIComponent(alias)}/access`, { method: "POST" });
            const accessPanel = access
                ? `<h3>Thông tin làm bài</h3><p>qCode luyện tập này được giữ nguyên khi bạn thoát hoặc mở lại bài.</p><dl><dt>qCode</dt><dd><code class="attempt-code">${escapeHtml(access.qCode)}</code></dd><dt>Exam Server</dt><dd><strong>${escapeHtml(access.examServer)}</strong></dd><dt>Endpoint</dt><dd><code>${escapeHtml(access.endpoint)}</code></dd></dl><button class="button button-secondary" id="copy-code">Sao chép qCode</button>${protocolHelp(q.protocolType, access)}`
                : "";
            main.innerHTML = `<div class="page-heading"><div><p class="eyebrow">${escapeHtml(q.alias)} · version ${q.version}</p><h1>${escapeHtml(q.title)}</h1></div><a class="button button-quiet" href="#/catalog">← Danh sách bài</a></div><div class="detail-layout"><article class="detail-card"><div class="detail-meta"><span class="protocol-tag">${escapeHtml(q.protocolType)}</span><span class="level-tag" data-level="${escapeHtml(q.level)}">${escapeHtml(q.level)}</span><span class="state-tag">${escapeHtml(q.supportStatus)}</span></div><div class="statement">${sanitizedStatement(q.statementHtml)}</div></article><aside class="side-panel"><section>${accessPanel}</section><section><dl><dt>Giao thức</dt><dd>${escapeHtml(q.protocolType)}</dd><dt>Độ khó</dt><dd>${escapeHtml(q.level)}</dd><dt>Mã bài</dt><dd>${escapeHtml(q.alias)}</dd></dl></section></aside></div><section class="communication-panel" aria-labelledby="communication-title"><header class="communication-header"><h2 id="communication-title"><span aria-hidden="true">☷</span> Lịch sử giao tiếp</h2><button class="communication-refresh" id="refresh-communications" type="button" aria-label="Làm mới lịch sử giao tiếp" title="Làm mới">↻</button></header><div id="question-communications"><div class="communication-loading">Đang đọc lịch sử…</div></div></section>`;
            if (access) {
                document.querySelector("#copy-code").onclick = () => copyText(access.qCode, "Đã sao chép qCode");
            }
            document.querySelector("#refresh-communications").onclick = () => loadQuestionCommunications(alias);
            await loadQuestionCommunications(alias);
        } catch (error) { errorView("Không mở được đề bài", error.message); }
    }

    async function loadQuestionCommunications(alias) {
        const target = document.querySelector("#question-communications");
        const refresh = document.querySelector("#refresh-communications");
        if (!target) return;
        if (refresh) refresh.disabled = true;
        try {
            const communications = await api(`/api/v1/attempts/questions/${encodeURIComponent(alias)}?limit=20`);
            if (!communications.length) {
                target.innerHTML = `<div class="communication-empty"><b>Chưa có giao tiếp</b><span>Chạy client với qCode của bài, sau đó nhấn làm mới để xem kết quả.</span></div>`;
                return;
            }
            target.innerHTML = communications.map(item => {
                const accepted = item.verdict === "ACCEPTED";
                const label = accepted ? "Accepted" : item.verdict.split("_").map(word => word.charAt(0) + word.slice(1).toLowerCase()).join(" ");
                const timestamp = new Date(item.finishedAt || item.startedAt).toLocaleString("vi-VN", { hour12: false });
                const value = (content, fallback = "—") => escapeHtml(content == null || content === "" ? fallback : content);
                return `<article class="communication-entry" data-verdict="${accepted ? "accepted" : "rejected"}"><div class="communication-result"><span class="communication-check" aria-hidden="true">${accepted ? "✓" : "×"}</span><span class="communication-verdict">${escapeHtml(label)}</span><time datetime="${escapeHtml(item.finishedAt || item.startedAt)}">${escapeHtml(timestamp)}</time></div><pre><span>| Input:</span> ${value(item.input, "Không có dữ liệu đầu vào")}
<span>| Expected:</span> ${value(item.expected, "Không có dữ liệu kỳ vọng")}
<span>| Submitted:</span> ${value(item.submitted, "Không được lưu ở phiên bản trước")}</pre></article>`;
            }).join("");
        } catch (error) {
            target.innerHTML = `<div class="communication-empty"><b>Không tải được lịch sử</b><span>${escapeHtml(error.message)}</span></div>`;
        } finally {
            if (refresh) refresh.disabled = false;
        }
    }

    function protocolHelp(protocol, access) {
        if (protocol.startsWith("WS_")) {
            return `<p class="auth-note">Dùng thư viện client PTIT đã tải về, nhưng đặt endpoint gọi dịch vụ về máy chấm này. qCode và kết quả chấm do hệ thống này quản lý.</p><pre><code>((BindingProvider) port).getRequestContext().put(
    BindingProvider.ENDPOINT_ADDRESS_PROPERTY,
    "${escapeHtml(access.endpoint.replace(/\?wsdl$/, ""))}"
);</code></pre><p class="auth-note">Bạn cũng có thể tạo lại client từ WSDL ở endpoint trên. Các bài so với ngày hiện tại dùng UTC.</p>`;
        }
        if (protocol === "WEBSOCKET") return `<p class="auth-note">Kết nối WebSocket tới endpoint trên. Gửi thông tin studentCode/qCode trong message start, rồi gửi answer bằng message submit trên cùng kết nối. Mỗi lần kết nối nhận input mới; kết quả lưu tại lịch sử bên dưới.</p>`;
        return "";
    }

    async function copyText(value, message) {
        await navigator.clipboard.writeText(value);
        toast(message);
    }

    function attemptView(id) {
        setActiveNav("attempts");
        const saved = JSON.parse(sessionStorage.getItem(`attempt:${id}`) || "null");
        if (!state.user) { location.hash = "#/login"; return; }
        if (!saved) { errorView("Không tìm thấy thông tin kết nối", "Mở lượt làm từ trang chi tiết bài để nhận lại qCode."); return; }
        const protocol = saved.protocolType || "NETWORK";
        const codePanel = saved.runtimeQCode ? `<h3>qCode dùng cho phiên này</h3><code class="attempt-code" id="runtime-code">${escapeHtml(saved.runtimeQCode)}</code><button class="button button-secondary" id="copy-code">Sao chép qCode</button><p>Dùng mã sinh viên <strong>${escapeHtml(state.user.studentCode)}</strong> và qCode trên trong handshake của client. Không tải lại hoặc chia sẻ qCode này.</p>` : `<h3>qCode đã được xóa khỏi trình duyệt</h3><p>Vì lý do an toàn, qCode chỉ hiển thị ngay sau khi tạo phiên và không thể khôi phục từ lịch sử.</p>`;
        const examReturn = saved.examSessionId ? `<a class="button button-secondary" href="#/exams/${saved.examSessionId}">Quay lại phiên thi</a>` : "";
        main.innerHTML = `<section><div class="page-heading"><div><p class="eyebrow">${escapeHtml(saved.alias)} · chi tiết phiên</p><h1>${escapeHtml(saved.title || "Lượt làm bài")}</h1></div><span class="countdown" id="countdown">--:--</span></div><div class="attempt-panel"><div class="status-line"><i class="status-dot" id="attempt-dot"></i><b id="attempt-status">Đang đọc trạng thái</b></div><div class="attempt-route"><p class="eyebrow">Packet route</p><div class="packet-route"><span class="packet-node">CLIENT</span><i class="packet-wire"></i><span class="packet-node active">${escapeHtml(protocol.split("_")[0])}</span><i class="packet-wire"></i><span class="packet-node">JUDGE</span></div></div>${codePanel}${examReturn}<p class="form-error" id="attempt-error"></p></div></section>`;
        const copyButton = document.querySelector("#copy-code");
        if (copyButton) copyButton.onclick = async () => { await navigator.clipboard.writeText(saved.runtimeQCode); toast("Đã sao chép qCode"); };
        updateCountdown(saved.deadlineAt); pollAttempt(id, saved.deadlineAt);
    }

    function updateCountdown(deadline) {
        const node = document.querySelector("#countdown"); if (!node) return;
        const seconds = Math.max(0, Math.floor((new Date(deadline).getTime() - Date.now()) / 1000));
        node.textContent = `${String(Math.floor(seconds / 60)).padStart(2, "0")}:${String(seconds % 60).padStart(2, "0")}`;
    }

    async function pollAttempt(id, deadline) {
        clearTimeout(pollTimer); updateCountdown(deadline);
        try {
            const attempt = await api(`/api/v1/attempts/${encodeURIComponent(id)}`);
            const status = document.querySelector("#attempt-status"); const dot = document.querySelector("#attempt-dot");
            if (!status || !dot) return;
            if (attempt.state === "CLOSED") {
                status.textContent = attempt.verdict ? `Verdict: ${attempt.verdict}` : `Phiên ${attempt.state.toLowerCase()}`;
                dot.classList.add(attempt.verdict === "ACCEPTED" ? "done" : "failed"); return;
            }
            status.textContent = attempt.state === "CLIENT_IDENTIFIED" ? "Client đã kết nối — đang chờ kết quả" : "Chờ client kết nối";
            pollTimer = setTimeout(() => pollAttempt(id, deadline), 1500);
        } catch (error) { const node = document.querySelector("#attempt-error"); if (node) node.textContent = error.message; }
    }

    function placeholderView(section, title, copy) {
        setActiveNav(section);
        main.innerHTML = `<section><p class="eyebrow">Phase 7 · đang mở rộng</p><h1>${escapeHtml(title)}</h1><p class="lede">${escapeHtml(copy)}</p><div class="empty-state spaced-state"><h3>Chưa có dữ liệu hiển thị</h3><p>Chức năng này sẽ dùng cùng phiên đăng nhập và không làm gián đoạn lượt đang chạy.</p><a class="button button-primary" href="#/catalog">Chọn bài luyện</a></div></section>`;
    }

    async function attemptHistoryView(page = 0) {
        setActiveNav("attempts");
        if (!state.user) { location.hash = "#/login"; return; }
        main.innerHTML = `<section><div class="page-heading"><div><p class="eyebrow">Nhật ký cá nhân</p><h1>Lượt làm gần đây</h1></div><p class="lede">Verdict và trạng thái của từng qCode, chỉ hiển thị cho tài khoản hiện tại.</p></div><div id="attempt-history" class="question-list"><div class="boot-state"><span class="packet-loader"></span></div></div></section>`;
        try {
            const result = await api(`/api/v1/attempts?page=${page}&size=20`);
            const target = document.querySelector("#attempt-history");
            if (!result.content.length) { target.innerHTML = `<div class="empty-state"><h3>Chưa có lượt làm</h3><p>Mở một bài luyện và tạo qCode đầu tiên.</p><a class="button button-primary" href="#/catalog">Chọn bài</a></div>`; return; }
            target.innerHTML = result.content.map(item => `<a class="question-row" data-history-id="${item.id}" href="#/attempts/${item.id}"><span class="question-alias">${escapeHtml(item.questionAlias)}</span><span class="question-title">${escapeHtml(item.questionTitle)}</span><span class="protocol-tag">${escapeHtml(item.protocolType)}</span><span class="level-tag" data-level="${item.verdict === "ACCEPTED" ? "EASY" : item.verdict ? "HARD" : ""}">${escapeHtml(item.verdict || item.state)}</span><span class="row-arrow">→</span></a>`).join("") + `<div class="pagination"><span>Trang ${result.page + 1}/${Math.max(1, result.totalPages)} · ${result.totalElements} lượt</span><div><button class="button button-secondary" data-history-page="${result.page - 1}" ${result.page <= 0 ? "disabled" : ""}>Trước</button><button class="button button-secondary" data-history-page="${result.page + 1}" ${result.page + 1 >= result.totalPages ? "disabled" : ""}>Sau</button></div></div>`;
            target.querySelectorAll("[data-history-id]").forEach(link => link.onclick = () => {
                const item = result.content.find(candidate => candidate.id === link.dataset.historyId);
                sessionStorage.setItem(`attempt:${item.id}`, JSON.stringify({ ...item, alias: item.questionAlias, title: item.questionTitle }));
            });
            target.querySelectorAll("[data-history-page]").forEach(button => button.onclick = () => attemptHistoryView(Number(button.dataset.historyPage)));
        } catch (error) { errorView("Không tải được lịch sử", error.message); }
    }

    function adminViewMarkup(alias) {
        return `<section class="admin-page"><div class="page-heading"><div><p class="eyebrow">Access control · admin</p><h1>Duyệt tài khoản và quản lý đề.</h1></div><p class="lede">Tài khoản chưa được duyệt không thể đăng nhập hoặc gọi API ngân hàng đề.</p></div>
            <p class="admin-shortcuts"><a class="button button-secondary" href="#/leaderboards/practice">BXH luyện tập và contest</a><a class="button button-secondary" href="#/login-sessions">Kiểm soát đăng nhập</a></p>
            <details class="admin-exam-builder"><summary>Phê duyệt tài khoản</summary><div class="admin-user-panel"><label for="admin-user-status">Trạng thái</label><select id="admin-user-status"><option value="PENDING">Chờ duyệt</option><option value="ACTIVE">Đang hoạt động</option><option value="DISABLED">Đã vô hiệu hóa</option><option value="">Tất cả</option></select><div id="admin-user-list" class="question-list"><div class="boot-state"><span class="packet-loader"></span></div></div></div></details>
            <details class="admin-exam-builder" open><summary id="exam-builder-title">Tạo contest</summary><form id="exam-template-form" class="form-panel exam-template-form"><input name="templateId" type="hidden"><div class="exam-basics"><div class="field"><label>Mã contest</label><input name="code" pattern="[A-Za-z0-9_-]{3,40}" required></div><div class="field"><label>Tên contest</label><input name="title" maxlength="200" required></div><div class="field"><label>Thời lượng (phút)</label><input name="durationMinutes" type="number" min="1" max="240" value="60" required></div><div class="field"><label>Điểm mỗi câu</label><input name="pointsEach" type="number" min="1" max="100" value="10" required></div><div class="field"><label>Chính sách xem lại</label><select name="reviewPolicy"><option value="AFTER_FINISH">Sau khi nộp bài</option><option value="AFTER_DEADLINE">Sau khi hết giờ</option><option value="NONE">Không cho xem lại</option></select></div></div><fieldset class="exam-mode"><legend>Cách chọn câu hỏi</legend><div class="exam-mode-options"><label><input type="radio" name="selectionMode" value="MANUAL" checked><span><b>Chọn câu hỏi</b><small>Nhập alias theo thứ tự mong muốn</small></span></label><label><input type="radio" name="selectionMode" value="RANDOM"><span><b>Random theo người thi</b><small>5 câu, mỗi người có thể nhận đề khác</small></span></label></div></fieldset><section class="exam-mode-panel" data-exam-mode-panel="MANUAL"><div class="field"><label for="exam-aliases">Alias, mỗi dòng một mã</label><textarea id="exam-aliases" name="aliases" rows="5" required></textarea></div></section><section class="exam-mode-panel" data-exam-mode-panel="RANDOM" hidden><div class="random-exam-intro"><b>Thiết lập 5 vị trí câu hỏi</b><span>Để trống một vị trí để random từ toàn bộ ngân hàng. Câu hỏi không lặp lại trong cùng lượt thi.</span></div><div class="random-exam-slots">${randomExamSlotsMarkup()}</div></section><div class="form-actions"><button class="button button-primary" type="submit" id="save-exam-template">Tạo contest</button><button class="button button-quiet" type="button" id="cancel-exam-edit" hidden>Hủy chỉnh sửa</button></div></form></details>
            <details class="admin-exam-builder" open><summary>Contest đang hoạt động</summary><div id="admin-exam-list" class="admin-exam-list"><div class="boot-state"><span class="packet-loader"></span></div></div></details>
            <form class="catalog-toolbar" id="admin-alias-form"><input class="search-input" name="alias" value="${escapeHtml(alias)}" placeholder="Nhập alias, ví dụ JNP-700" required><button class="button button-primary">Mở versions</button></form><div id="admin-workspace"></div></section>`;
    }

    async function adminView(alias = "") {
        setActiveNav("admin");
        if (state.user?.role !== "ADMIN") { errorView("Không có quyền truy cập", "Khu vực này chỉ dành cho quản trị viên."); return; }
        main.innerHTML = adminViewMarkup(alias);
        document.querySelector("#admin-alias-form").onsubmit = event => { event.preventDefault(); adminView(new FormData(event.currentTarget).get("alias").trim().toUpperCase()); };
        const examForm = document.querySelector("#exam-template-form");
        examForm.onsubmit = createExamTemplate;
        setupExamTemplateForm(examForm);
        document.querySelector("#cancel-exam-edit").onclick = () => resetExamTemplateForm(examForm, true);
        document.querySelector("#admin-user-status").onchange = loadAdminUsers;
        await Promise.all([loadAdminUsers(), loadAdminExams()]);
        if (alias) await loadAdminVersions(alias);
    }

    async function loadAdminUsers() {
        const target = document.querySelector("#admin-user-list");
        if (!target) return;
        target.innerHTML = `<div class="boot-state"><span class="packet-loader"></span></div>`;
        const status = document.querySelector("#admin-user-status")?.value || "";
        try {
            const users = await api(`/api/v1/admin/users${status ? `?status=${encodeURIComponent(status)}` : ""}`);
            if (!users.length) {
                target.innerHTML = `<div class="empty-state"><h3>Không có tài khoản</h3><p>Không có tài khoản nào ở trạng thái đã chọn.</p></div>`;
                return;
            }
            target.innerHTML = users.map(user => {
                const approve = user.status !== "ACTIVE";
                const action = approve ? "approve" : "disable";
                const label = approve ? "Duyệt tài khoản" : "Vô hiệu hóa";
                return `<article class="admin-user-row"><div><b>${escapeHtml(user.displayName)}</b><code>${escapeHtml(user.studentCode)}</code><small>Đăng ký ${escapeHtml(new Date(user.createdAt).toLocaleString("vi-VN"))}</small><a href="#/login-sessions/users/${encodeURIComponent(user.id)}">Xem phiên đăng nhập</a></div><span class="state-tag">${escapeHtml(user.status)}</span><button class="button ${approve ? "button-primary" : "button-danger"}" data-review-user="${escapeHtml(user.id)}" data-review-action="${action}" data-review-code="${escapeHtml(user.studentCode)}">${label}</button></article>`;
            }).join("");
            target.querySelectorAll("[data-review-user]").forEach(button => {
                button.onclick = () => reviewAdminUser(button);
            });
        } catch (error) {
            target.innerHTML = `<div class="empty-state"><h3>Không tải được tài khoản</h3><p>${escapeHtml(error.message)}</p></div>`;
        }
    }

    async function reviewAdminUser(button) {
        const approve = button.dataset.reviewAction === "approve";
        const verb = approve ? "duyệt" : "vô hiệu hóa";
        if (!window.confirm(`Bạn chắc chắn muốn ${verb} tài khoản ${button.dataset.reviewCode}?`)) return;
        button.disabled = true;
        try {
            await api(`/api/v1/admin/users/${encodeURIComponent(button.dataset.reviewUser)}/${button.dataset.reviewAction}`, { method: "POST" });
            toast(`Đã ${verb} tài khoản ${button.dataset.reviewCode}`);
            await loadAdminUsers();
        } catch (error) {
            toast(error.message, "error");
            button.disabled = false;
        }
    }

    async function loadAdminVersions(alias) {
        const target = document.querySelector("#admin-workspace");
        target.innerHTML = `<div class="boot-state"><span class="packet-loader"></span></div>`;
        try {
            const versions = await api(`/api/v1/admin/questions/${encodeURIComponent(alias)}/versions`);
            const current = versions.find(item => item.current) || versions[0];
            target.innerHTML = `<div class="detail-layout admin-workspace"><section class="detail-card"><p class="eyebrow">Preview ${escapeHtml(alias)} · v${current.version}</p><div class="statement" id="admin-preview">${sanitizedStatement(current.statementHtml)}</div></section><aside class="side-panel"><section><h3>Versions</h3><div class="version-list">${versions.map(item => `<button class="button ${item.current ? "button-primary" : "button-secondary"}" data-preview-version="${item.version}">v${item.version}${item.current ? " · current" : item.publishedAt ? " · published" : " · draft"}</button>`).join("")}</div></section><section><h3>Tạo draft</h3><form id="draft-form"><div class="field"><label for="draft-status">Trạng thái hỗ trợ</label><select id="draft-status" name="supportStatus">${["SUPPORTED","INFERRED_CONTRACT","NEEDS_QUESTION_DECISION","DISABLED","UNASSESSED"].map(value => `<option ${value === current.supportStatus ? "selected" : ""}>${value}</option>`).join("")}</select></div><div class="field"><label for="draft-html">Nội dung HTML</label><textarea id="draft-html" name="statementHtml" rows="10" required>${escapeHtml(current.statementHtml)}</textarea></div><button class="button button-primary">Lưu draft mới</button></form></section><section id="publish-panel"><h3>Publish version đang xem</h3><p>Version current được đổi nguyên tử; attempt cũ vẫn giữ questionVersionId ban đầu.</p><button class="button button-secondary" id="publish-version" data-version="${current.version}">${current.current ? "Đang được publish" : `Publish v${current.version}`}</button></section></aside></div>`;
            target.querySelectorAll("[data-preview-version]").forEach(button => button.onclick = () => previewAdminVersion(alias, Number(button.dataset.previewVersion)));
            target.querySelector("#draft-form").onsubmit = event => createAdminDraft(event, alias);
            target.querySelector("#publish-version").onclick = event => publishAdminVersion(alias, Number(event.currentTarget.dataset.version));
        } catch (error) { target.innerHTML = `<div class="empty-state"><h3>Không mở được versions</h3><p>${escapeHtml(error.message)}</p></div>`; }
    }

    async function previewAdminVersion(alias, version) {
        try {
            const item = await api(`/api/v1/admin/questions/${encodeURIComponent(alias)}/versions/${version}`);
            document.querySelector("#admin-preview").innerHTML = sanitizedStatement(item.statementHtml);
            const publish = document.querySelector("#publish-version");
            publish.dataset.version = item.version; publish.textContent = item.current ? "Đang được publish" : `Publish v${item.version}`;
            document.querySelector("#draft-html").value = item.statementHtml;
            document.querySelector("#draft-status").value = item.supportStatus;
        } catch (error) { toast(error.message, "error"); }
    }

    async function createAdminDraft(event, alias) {
        event.preventDefault(); const button = event.currentTarget.querySelector("button"); button.disabled = true;
        try {
            const data = Object.fromEntries(new FormData(event.currentTarget));
            const created = await api(`/api/v1/admin/questions/${encodeURIComponent(alias)}/versions`, { method: "POST", body: JSON.stringify(data) });
            toast(`Đã tạo draft v${created.version}`); await loadAdminVersions(alias); await previewAdminVersion(alias, created.version);
        } catch (error) { toast(error.message, "error"); button.disabled = false; }
    }

    async function publishAdminVersion(alias, version) {
        if (!window.confirm(`Publish ${alias} v${version}? Người học mới sẽ nhận version này.`)) return;
        try {
            await api(`/api/v1/admin/questions/${encodeURIComponent(alias)}/versions/${version}/publish`, { method: "POST" });
            toast(`Đã publish ${alias} v${version}`); await loadAdminVersions(alias);
        } catch (error) { toast(error.message, "error"); }
    }

    async function createExamTemplate(event) {
        event.preventDefault();
        const form = event.currentTarget;
        const data = Object.fromEntries(new FormData(form));
        const randomMode = data.selectionMode === "RANDOM";
        const aliases = randomMode ? [] : data.aliases.split(/\r?\n|,/).map(value => value.trim()).filter(Boolean);
        const randomSlots = randomMode ? [...form.querySelectorAll(".random-exam-slot")].map(slot => ({
            protocolFamily: slot.querySelector("[data-random-family]").value || null,
            protocolType: slot.querySelector("[data-random-protocol]").value || null
        })) : [];
        const button = form.querySelector("button[type='submit']");
        button.disabled = true;
        try {
            const editing = Boolean(data.templateId);
            const endpoint = editing ? `/api/v1/admin/exams/${encodeURIComponent(data.templateId)}` : "/api/v1/admin/exams";
            const created = await api(endpoint, { method: editing ? "PUT" : "POST", body: JSON.stringify({
                code: data.code, title: data.title, durationSeconds: Number(data.durationMinutes) * 60,
                reviewPolicy: data.reviewPolicy, selectionMode: data.selectionMode,
                questionAliases: aliases, randomSlots, pointsEach: Number(data.pointsEach)
            }) });
            toast(`${editing ? "Đã cập nhật" : "Đã tạo"} contest ${created.code}${randomMode ? " với 5 vị trí random" : ""}`);
            form.reset();
            resetExamTemplateForm(form, true);
            await loadAdminExams();
        } catch (error) { toast(error.message, "error"); }
        finally { button.disabled = false; }
    }

    async function loadAdminExams() {
        const target = document.querySelector("#admin-exam-list");
        if (!target) return;
        target.innerHTML = `<div class="boot-state"><span class="packet-loader"></span></div>`;
        try {
            adminExamTemplates = await api("/api/v1/admin/exams");
            if (!adminExamTemplates.length) {
                target.innerHTML = `<div class="empty-state"><h3>Chưa có contest</h3><p>Tạo contest đầu tiên bằng biểu mẫu phía trên.</p></div>`;
                return;
            }
            target.innerHTML = adminExamTemplates.map(template => `<article class="admin-exam-row"><div class="admin-exam-code"><span>${escapeHtml(template.code)}</span><small>${template.selectionMode === "RANDOM" ? "Random theo người thi" : "Chọn câu hỏi"}</small></div><div class="admin-exam-name"><b>${escapeHtml(template.title)}</b><small>${template.questionCount} câu · ${Math.round(template.durationSeconds / 60)} phút · ${template.totalPoints} điểm</small></div><span class="state-tag">${escapeHtml(template.reviewPolicy)}</span><div class="admin-exam-actions"><button class="button button-secondary" type="button" data-edit-exam="${escapeHtml(template.id)}">Sửa</button><button class="button button-danger" type="button" data-delete-exam="${escapeHtml(template.id)}" data-exam-code="${escapeHtml(template.code)}">Xóa</button></div></article>`).join("");
            target.querySelectorAll("[data-edit-exam]").forEach(button => {
                button.onclick = () => editAdminExam(button.dataset.editExam);
            });
            target.querySelectorAll("[data-delete-exam]").forEach(button => {
                button.onclick = () => deleteAdminExam(button.dataset.deleteExam, button.dataset.examCode);
            });
        } catch (error) {
            target.innerHTML = `<div class="empty-state"><h3>Không tải được contest</h3><p>${escapeHtml(error.message)}</p></div>`;
        }
    }

    function editAdminExam(templateId) {
        const template = adminExamTemplates.find(item => item.id === templateId);
        const form = document.querySelector("#exam-template-form");
        if (!template || !form) return;
        form.elements.templateId.value = template.id;
        form.elements.code.value = template.code;
        form.elements.title.value = template.title;
        form.elements.durationMinutes.value = Math.round(template.durationSeconds / 60);
        form.elements.pointsEach.value = template.pointsEach;
        form.elements.reviewPolicy.value = template.reviewPolicy;
        form.querySelector(`input[name="selectionMode"][value="${template.selectionMode}"]`).checked = true;
        form.elements.aliases.value = template.questionAliases.join("\n");
        syncExamSelectionMode(form);
        form.querySelectorAll(".random-exam-slot").forEach((slot, index) => {
            const filter = template.randomSlots[index]?.filter || {};
            slot.querySelector("[data-random-family]").value = filter.protocolFamily || "";
            updateRandomExamSlot(slot);
            slot.querySelector("[data-random-protocol]").value = filter.protocolType || "";
        });
        document.querySelector("#exam-builder-title").textContent = `Sửa contest ${template.code}`;
        document.querySelector("#save-exam-template").textContent = "Lưu thay đổi";
        document.querySelector("#cancel-exam-edit").hidden = false;
        form.closest("details").open = true;
        form.scrollIntoView({ behavior: "smooth", block: "start" });
    }

    async function deleteAdminExam(templateId, code) {
        if (!window.confirm(`Xóa contest ${code}? Contest sẽ không nhận lượt thi mới, nhưng kết quả cũ vẫn được giữ.`)) return;
        try {
            await api(`/api/v1/admin/exams/${encodeURIComponent(templateId)}`, { method: "DELETE" });
            const form = document.querySelector("#exam-template-form");
            if (form?.elements.templateId.value === templateId) resetExamTemplateForm(form, true);
            toast(`Đã xóa contest ${code}`);
            await loadAdminExams();
        } catch (error) { toast(error.message, "error"); }
    }

    function randomExamSlotsMarkup() {
        const familyOptions = catalogFamilies.map(family => `<option value="${family}">${family}</option>`).join("");
        return Array.from({ length: 5 }, (_, index) => `<article class="random-exam-slot"><span class="random-slot-number">${index + 1}</span><label><span>Chủ đề lớn</span><select data-random-family><option value="">Tất cả chủ đề</option>${familyOptions}</select></label><label><span>Chủ đề con</span><select data-random-protocol disabled><option value="">Random tất cả dạng bài</option></select></label></article>`).join("");
    }

    function setupExamTemplateForm(form) {
        form.querySelectorAll("input[name='selectionMode']").forEach(input => {
            input.addEventListener("change", () => syncExamSelectionMode(form));
        });
        form.querySelectorAll(".random-exam-slot").forEach(slot => {
            slot.querySelector("[data-random-family]").addEventListener("change", () => updateRandomExamSlot(slot));
        });
        syncExamSelectionMode(form);
    }

    function syncExamSelectionMode(form) {
        const mode = form.querySelector("input[name='selectionMode']:checked").value;
        form.querySelectorAll("[data-exam-mode-panel]").forEach(panel => {
            panel.hidden = panel.dataset.examModePanel !== mode;
        });
        form.elements.aliases.required = mode === "MANUAL";
    }

    function updateRandomExamSlot(slot) {
        const family = slot.querySelector("[data-random-family]").value;
        const protocolSelect = slot.querySelector("[data-random-protocol]");
        const protocols = family
            ? catalogProtocols.filter(protocol => protocol === family || protocol.startsWith(`${family}_`))
            : [];
        protocolSelect.disabled = !family;
        protocolSelect.innerHTML = `<option value="">${family ? `Mọi dạng ${escapeHtml(family)}` : "Random tất cả dạng bài"}</option>${protocols.map(protocol => `<option value="${protocol}">${escapeHtml(protocolTopic(protocol))}</option>`).join("")}`;
    }

    function resetExamTemplateForm(form, resetValues = false) {
        if (resetValues) form.reset();
        form.querySelectorAll(".random-exam-slot").forEach(updateRandomExamSlot);
        syncExamSelectionMode(form);
        form.elements.templateId.value = "";
        const title = document.querySelector("#exam-builder-title");
        const submit = document.querySelector("#save-exam-template");
        const cancel = document.querySelector("#cancel-exam-edit");
        if (title) title.textContent = "Tạo contest";
        if (submit) submit.textContent = "Tạo contest";
        if (cancel) cancel.hidden = true;
    }

    async function examsView() {
        setActiveNav("exams");
        if (!state.user) { location.hash = "#/login"; return; }
        main.innerHTML = `<section><div class="page-heading"><div><p class="eyebrow">Mô phỏng kỳ thi</p><h1>Thi thử theo nhịp thật.</h1></div><p class="lede">Một đồng hồ chung, qCode riêng cho từng câu và điểm lấy trực tiếp từ verdict.</p></div><div id="exam-list" class="exam-grid"><div class="boot-state"><span class="packet-loader"></span></div></div></section>`;
        try {
            const templates = await api("/api/v1/exams"); const target = document.querySelector("#exam-list");
            if (!templates.length) { target.innerHTML = `<div class="empty-state"><h3>Chưa có bộ đề đang mở</h3><p>Quản trị viên cần tạo template trước khi bắt đầu thi.</p></div>`; return; }
            target.innerHTML = templates.map(item => `<article class="exam-card"><p class="eyebrow">${escapeHtml(item.code)}</p><h2>${escapeHtml(item.title)}</h2><dl><dt>Thời lượng</dt><dd>${Math.round(item.durationSeconds / 60)} phút</dd><dt>Số câu</dt><dd>${item.questionCount}</dd><dt>Điểm tối đa</dt><dd>${item.totalPoints}</dd><dt>Xem lại</dt><dd>${escapeHtml(item.reviewPolicy)}</dd></dl><button class="button button-primary" data-start-exam="${item.id}">Bắt đầu thi</button></article>`).join("");
            target.querySelectorAll("[data-start-exam]").forEach(button => button.onclick = () => startExam(button.dataset.startExam));
        } catch (error) { errorView("Không tải được bộ đề", error.message); }
    }

    async function startExam(templateId) {
        if (!window.confirm("Bắt đầu tính giờ ngay bây giờ? Đồng hồ không dừng khi đóng trang.")) return;
        try { const session = await api(`/api/v1/exams/${templateId}/sessions`, { method: "POST" }); location.hash = `#/exams/${session.id}`; }
        catch (error) { toast(error.message, "error"); }
    }

    async function examSessionView(sessionId) {
        setActiveNav("exams");
        if (!state.user) { location.hash = "#/login"; return; }
        const previouslyOpen = new Set([...document.querySelectorAll(".exam-question[open]")]
            .map(item => Number(item.dataset.position)));
        try {
            const session = await api(`/api/v1/exams/sessions/${sessionId}`);
            const closed = session.state !== "ACTIVE";
            if (!closed) {
                state.examAccess[sessionId] ||= {};
                const missing = session.items.filter(item => !state.examAccess[sessionId][item.position]);
                const loaded = await Promise.all(missing.map(item => api(
                    `/api/v1/exams/sessions/${session.id}/items/${item.position}/access`, { method: "POST" }
                )));
                loaded.forEach(access => { state.examAccess[sessionId][access.position] = access; });
            }
            const questionNav = session.items.map(item => {
                const accepted = item.verdict === "ACCEPTED";
                return `<button class="exam-question-jump" type="button" data-jump-question="${item.position}" data-state="${accepted ? "accepted" : item.verdict ? "judged" : "pending"}"><span>${item.position}</span><small>${accepted ? "AC" : item.verdict ? "Đã chấm" : "Chưa nộp"}</small></button>`;
            }).join("");
            const itemHtml = session.items.map(item => {
                const access = state.examAccess[sessionId]?.[item.position];
                const qCode = access?.qCode || item.qCode;
                const verdict = item.verdict || (item.attemptId ? "ĐÃ KẾT NỐI" : "CHƯA NỘP");
                const connection = qCode ? `<aside class="exam-connection"><div><span>qCode</span><code>${escapeHtml(qCode)}</code></div>${access ? `<div><span>Exam Server</span><strong>${escapeHtml(access.examServer)}</strong></div><div><span>Endpoint</span><code>${escapeHtml(access.endpoint)}</code></div>${protocolHelp(item.protocolType, access)}` : ""}<button class="button button-secondary" type="button" data-copy-qcode="${escapeHtml(qCode)}">Sao chép qCode</button></aside>` : "";
                const statement = item.statementHtml
                    ? `<div class="statement exam-statement">${sanitizedStatement(item.statementHtml)}</div>`
                    : `<div class="exam-review-locked"><b>Nội dung đề đang được khóa</b><span>Chính sách của contest không cho phép xem lại đề ở thời điểm này.</span></div>`;
                const open = previouslyOpen.size ? previouslyOpen.has(item.position) : item.position === 1;
                return `<details class="exam-question" data-position="${item.position}" id="exam-question-${item.position}" ${open ? "open" : ""}><summary><span class="exam-question-number">Câu ${item.position}</span><span class="exam-question-heading"><b>${escapeHtml(item.questionTitle)}</b><small>${escapeHtml(item.questionAlias)}</small></span><span class="protocol-tag">${escapeHtml(item.protocolType)}</span><span class="exam-verdict" data-state="${item.verdict === "ACCEPTED" ? "accepted" : item.verdict ? "judged" : "pending"}">${escapeHtml(verdict)}</span><span class="exam-chevron" aria-hidden="true">⌄</span></summary><div class="exam-question-body"><article>${statement}</article>${connection}</div></details>`;
            }).join("");
            const acceptedCount = session.items.filter(item => item.verdict === "ACCEPTED").length;
            main.innerHTML = `<section class="exam-workspace"><header class="exam-session-header"><div><p class="eyebrow">${escapeHtml(session.state)} · ${escapeHtml(session.reviewPolicy)}</p><h1>${escapeHtml(session.templateTitle)}</h1><p>Mỗi câu có qCode riêng cho lượt thi này.</p></div><div class="exam-clock"><span>Còn lại</span><strong class="countdown" id="countdown">--:--</strong></div></header><div class="exam-progress"><div><b>${session.score}/${session.totalPoints}</b><span>điểm</span></div><div><b>${acceptedCount}/${session.items.length}</b><span>câu Accepted</span></div><nav aria-label="Đi tới câu hỏi">${questionNav}</nav></div><div class="exam-question-list">${itemHtml}</div><footer class="exam-session-footer">${closed ? `<p>${session.reviewAllowed ? "Đã mở quyền xem lại theo chính sách contest." : "Contest không cho phép xem lại nội dung đề."}</p>` : `<p>Đồng hồ tiếp tục chạy khi đóng trang. Hãy kiểm tra đủ qCode trước khi làm bài.</p><button class="button button-danger" id="finish-exam">Kết thúc và chấm điểm</button>`}</footer></section>`;
            updateCountdown(session.deadlineAt);
            document.querySelectorAll("[data-copy-qcode]").forEach(button => button.onclick = () => copyText(button.dataset.copyQcode, "Đã sao chép qCode"));
            document.querySelectorAll("[data-jump-question]").forEach(button => button.onclick = () => {
                const question = document.querySelector(`#exam-question-${button.dataset.jumpQuestion}`);
                question.open = true;
                question.scrollIntoView({ behavior: "smooth", block: "start" });
            });
            if (!closed) {
                document.querySelector("#finish-exam").onclick = () => finishExam(session.id);
                pollTimer = setTimeout(() => examSessionView(sessionId), 5000);
            }
        } catch (error) { errorView("Không mở được phiên thi", error.message); }
    }

    async function finishExam(sessionId) {
        if (!window.confirm("Kết thúc phiên thi? Các câu chưa nộp sẽ không có điểm.")) return;
        try { await api(`/api/v1/exams/sessions/${sessionId}/finish`, { method: "POST" }); await examSessionView(sessionId); }
        catch (error) { toast(error.message, "error"); }
    }

    function errorView(title, message) {
        main.innerHTML = `<section class="empty-state"><p class="eyebrow">Không hoàn tất đường truyền</p><h1>${escapeHtml(title)}</h1><p>${escapeHtml(message)}</p><a class="button button-primary" href="#/catalog">Về danh sách bài</a></section>`;
    }

    const leaderboardDate = value => value ? new Date(value).toLocaleString("vi-VN") : "—";
    const leaderboardRate = user => user.submissions ? `${(100 * user.acceptedSubmissions / user.submissions).toFixed(1)}%` : "—";
    const leaderboardTime = seconds => `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;

    function leaderboardPager(page) {
        const totalPages = Math.ceil(page.totalElements / page.size);
        return `<nav class="leaderboard-pagination" aria-label="Phân trang bảng xếp hạng"><span>${page.totalElements} kết quả · Trang ${page.page + 1}/${Math.max(1, totalPages)}</span><div><button class="button button-quiet" data-leaderboard-page="${page.page - 1}" ${page.page <= 0 ? "disabled" : ""}>Trước</button><button class="button button-quiet" data-leaderboard-page="${page.page + 1}" ${page.page + 1 >= totalPages ? "disabled" : ""}>Sau</button></div></nav>`;
    }
    function bindLeaderboardPager(target, callback) {
        target.querySelectorAll("[data-leaderboard-page]").forEach(button => button.onclick = () => callback(Number(button.dataset.leaderboardPage)));
    }
    function practiceBoardMarkup(board) {
        if (!board.content.length) return `<div class="empty-state"><h2>Chưa có kết quả</h2><p>Không có sinh viên khớp bộ lọc.</p></div>${leaderboardPager(board)}`;
        return `<div class="leaderboard-table-wrap"><table class="leaderboard-table"><caption>BXH luyện tập — bấm vào sinh viên để xem thống kê</caption><thead><tr><th scope="col">Hạng</th><th scope="col">Sinh viên</th><th scope="col">Bài AC</th><th scope="col">Bài đã thử</th><th scope="col">Lượt chấm</th><th scope="col">Tỷ lệ AC</th><th scope="col">AC gần nhất</th></tr></thead><tbody>${board.content.map(user => `<tr><td class="leaderboard-rank">${user.rank}</td><th scope="row"><a class="leaderboard-user" href="#/leaderboards/users/${encodeURIComponent(user.userId)}"><b>${escapeHtml(user.displayName)}</b><small>${escapeHtml(user.studentCode)}</small></a></th><td class="leaderboard-solved">${user.solvedCount}</td><td>${user.attemptedCount}</td><td>${user.submissions}</td><td>${leaderboardRate(user)}</td><td>${escapeHtml(leaderboardDate(user.lastAcceptedAt))}</td></tr>`).join("")}</tbody></table></div>${leaderboardPager(board)}`;
    }
    function contestBoardMarkup(board) {
        const page = board.standings;
        if (!page.content.length) return `<div class="empty-state"><h2>Chưa có người thi</h2><p>Contest chưa có người tham gia khớp bộ lọc.</p></div>${leaderboardPager(page)}`;
        const positions = [...new Set(page.content.flatMap(row => row.problems.map(problem => problem.position)))].sort((a, b) => a - b);
        const states = { ACTIVE: "Đang thi", FINISHED: "Đã kết thúc", EXPIRED: "Hết giờ" };
        return `<p class="leaderboard-note">${escapeHtml(board.contest.title)} · ${board.contest.participantCount} sinh viên${board.contest.active ? "" : " · Đã lưu trữ"}</p><div class="leaderboard-table-wrap"><table class="leaderboard-table"><caption>BXH contest — lượt tốt nhất của mỗi sinh viên</caption><thead><tr><th scope="col">Hạng</th><th scope="col">Sinh viên</th><th scope="col">Điểm</th><th scope="col">AC</th><th scope="col">Phạt (phút:giây)</th>${positions.map(position => `<th scope="col">Câu ${position}</th>`).join("")}<th scope="col">Trạng thái</th></tr></thead><tbody>${page.content.map(user => `<tr><td class="leaderboard-rank">${user.rank}</td><th scope="row"><b>${escapeHtml(user.displayName)}</b><small class="leaderboard-student-code">${escapeHtml(user.studentCode)}</small></th><td class="leaderboard-solved">${user.score}/${user.totalPoints}</td><td>${user.solvedCount}</td><td>${leaderboardTime(user.penaltySeconds)}</td>${positions.map(position => {
            const problem = user.problems.find(item => item.position === position);
            if (!problem) return "<td>—</td>";
            const title = `${problem.alias} · ${problem.title} · ${problem.points} điểm · ${problem.submissions} lượt chấm`;
            return `<td title="${escapeHtml(title)}"><span class="leaderboard-problem ${problem.acceptedAt ? "is-accepted" : problem.submissions ? "is-wrong" : ""}">${problem.acceptedAt ? `AC${problem.wrongAttempts ? ` (+${problem.wrongAttempts})` : ""}` : problem.submissions ? `−${problem.submissions}` : "—"}</span><small class="leaderboard-problem-alias">${escapeHtml(problem.alias)}</small></td>`;
        }).join("")}<td>${escapeHtml(states[user.state] || user.state)}</td></tr>`).join("")}</tbody></table></div>${leaderboardPager(page)}`;
    }

    async function leaderboardView(mode = "practice", id = "") {
        setActiveNav("leaderboards");
        if (state.user?.role !== "ADMIN") { errorView("Không có quyền truy cập", "Chỉ quản trị viên được xem bảng xếp hạng và thống kê sinh viên."); return; }
        if (mode === "users" && id) { await practiceUserStatsView(id); return; }
        mode = mode === "contests" ? "contests" : "practice";
        const filter = leaderboardFilters[mode];
        if (mode === "contests" && id && id !== filter.contestId) { filter.contestId = id; filter.page = 0; }
        const requestId = ++leaderboardRequestId;
        main.innerHTML = `<section class="leaderboard-page"><div class="page-heading"><div><p class="eyebrow">Admin only</p><h1>Bảng xếp hạng</h1></div><button class="button button-secondary" id="leaderboard-refresh">Làm mới</button></div><nav class="leaderboard-tabs" aria-label="Loại bảng xếp hạng"><a href="#/leaderboards/practice" ${mode === "practice" ? 'aria-current="page"' : ""}>Luyện tập</a><a href="#/leaderboards/contests" ${mode === "contests" ? 'aria-current="page"' : ""}>Contest</a></nav><p class="leaderboard-note">${mode === "practice" ? "Mỗi bài AC được tính một lần qua tất cả version. Bằng số bài, ưu tiên ít lượt chấm hơn. Chỉ tính luyện tập, không tính contest hoặc lỗi server." : "Xếp theo điểm giảm dần, rồi tổng thời gian phạt tăng dần. Mỗi lần sai trước AC cộng 20 phút; chỉ câu AC mới cộng phạt. Lấy lượt thi tốt nhất của mỗi sinh viên, không tính bài nộp sau khi kết thúc hoặc hết giờ."}</p>${mode === "contests" ? '<div class="field"><label for="leaderboard-contest">Chọn contest</label><select id="leaderboard-contest" disabled><option>Đang tải contest…</option></select></div>' : ""}<form class="catalog-toolbar" id="leaderboard-search"><input class="search-input" name="keyword" aria-label="Tìm sinh viên" placeholder="Tìm mã sinh viên hoặc tên" maxlength="100" value="${escapeHtml(filter.keyword)}"><button class="button button-primary">Tìm kiếm</button></form><div id="leaderboard-content"><div class="communication-loading">Đang tải bảng xếp hạng…</div></div></section>`;
        const target = document.querySelector("#leaderboard-content");
        document.querySelector("#leaderboard-refresh").onclick = () => leaderboardView(mode, mode === "contests" ? filter.contestId : "");
        document.querySelector("#leaderboard-search").onsubmit = event => { event.preventDefault(); filter.keyword = new FormData(event.currentTarget).get("keyword").trim(); filter.page = 0; leaderboardView(mode, mode === "contests" ? filter.contestId : ""); };
        try {
            const params = new URLSearchParams({ page: filter.page, size: 25, keyword: filter.keyword });
            let board;
            if (mode === "contests") {
                const contests = await api("/api/v1/admin/leaderboards/contests");
                if (requestId !== leaderboardRequestId || state.user?.role !== "ADMIN") return;
                const select = document.querySelector("#leaderboard-contest");
                if (!select) return;
                if (!contests.length) { select.innerHTML = '<option>Chưa có contest</option>'; target.innerHTML = '<div class="empty-state"><h2>Chưa có contest</h2></div>'; return; }
                if (!contests.some(contest => contest.id === filter.contestId)) filter.contestId = contests[0].id;
                select.innerHTML = contests.map(contest => `<option value="${escapeHtml(contest.id)}">${escapeHtml(contest.code)} · ${escapeHtml(contest.title)}${contest.active ? "" : " (đã lưu trữ)"}</option>`).join("");
                select.value = filter.contestId; select.disabled = false;
                select.onchange = () => { filter.page = 0; location.hash = `#/leaderboards/contests/${encodeURIComponent(select.value)}`; };
                board = await api(`/api/v1/admin/leaderboards/contests/${encodeURIComponent(filter.contestId)}?${params}`);
            } else board = await api(`/api/v1/admin/leaderboards/practice?${params}`);
            if (requestId !== leaderboardRequestId || state.user?.role !== "ADMIN") return;
            target.innerHTML = mode === "practice" ? practiceBoardMarkup(board) : contestBoardMarkup(board);
            bindLeaderboardPager(target, page => { filter.page = page; leaderboardView(mode, mode === "contests" ? filter.contestId : ""); });
        } catch (error) { if (requestId === leaderboardRequestId) target.innerHTML = `<div class="empty-state"><h2>Không tải được bảng xếp hạng</h2><p>${escapeHtml(error.message)}</p></div>`; }
    }

    async function practiceUserStatsView(userId, page = 0) {
        if (state.user?.role !== "ADMIN") { errorView("Không có quyền truy cập", "Chỉ quản trị viên được xem thống kê sinh viên."); return; }
        const requestId = ++leaderboardRequestId;
        main.innerHTML = `<section class="leaderboard-page"><div class="page-heading"><div><p class="eyebrow">Admin · Thống kê luyện tập</p><h1>Thống kê sinh viên</h1></div><a class="button button-quiet" href="#/leaderboards/practice">← BXH luyện tập</a></div><div id="leaderboard-user-stats"><div class="communication-loading">Đang tải thống kê…</div></div></section>`;
        const target = document.querySelector("#leaderboard-user-stats");
        try {
            const stats = await api(`/api/v1/admin/leaderboards/practice/users/${encodeURIComponent(userId)}?page=${page}&size=25`);
            if (requestId !== leaderboardRequestId || state.user?.role !== "ADMIN") return;
            const user = stats.user;
            const breakdown = (title, values) => `<section class="leaderboard-breakdown"><h3>${title}</h3>${values.length ? `<dl>${values.map(item => `<div><dt>${escapeHtml(item.label)}</dt><dd>${item.solvedCount} bài</dd></div>`).join("")}</dl>` : '<p>Chưa có bài AC.</p>'}</section>`;
            target.innerHTML = `<h2>${escapeHtml(user.displayName)} <small>${escapeHtml(user.studentCode)}</small></h2><div class="leaderboard-metrics"><div><b>#${user.rank}</b><span>Hạng luyện tập</span></div><div><b>${user.solvedCount}</b><span>Bài đã AC</span></div><div><b>${user.attemptedCount}</b><span>Bài đã thử</span></div><div><b>${user.submissions}</b><span>Lượt chấm</span></div><div><b>${leaderboardRate(user)}</b><span>Tỷ lệ lượt AC</span></div></div><div class="leaderboard-breakdowns">${breakdown("Theo giao thức", stats.protocols)}${breakdown("Theo độ khó", stats.levels)}</div><h3>Bài luyện tập đã Accepted (${user.solvedCount})</h3>${stats.solvedQuestions.content.length ? `<div class="leaderboard-table-wrap"><table class="leaderboard-table"><caption>Danh sách bài đã làm được, mỗi bài xuất hiện một lần</caption><thead><tr><th scope="col">Mã bài</th><th scope="col">Tên bài</th><th scope="col">Giao thức</th><th scope="col">Độ khó</th><th scope="col">Lượt chấm</th><th scope="col">AC đầu tiên</th><th scope="col">AC gần nhất</th></tr></thead><tbody>${stats.solvedQuestions.content.map(question => `<tr><th scope="row"><a href="#/questions/${encodeURIComponent(question.alias)}">${escapeHtml(question.alias)}</a></th><td>${escapeHtml(question.title)}</td><td>${escapeHtml(question.protocolType)}</td><td>${escapeHtml(question.level)}</td><td>${question.submissions}</td><td>${escapeHtml(leaderboardDate(question.firstAcceptedAt))}</td><td>${escapeHtml(leaderboardDate(question.lastAcceptedAt))}</td></tr>`).join("")}</tbody></table></div>` : '<div class="empty-state"><p>Chưa có bài luyện tập Accepted ở trang này.</p></div>'}${leaderboardPager(stats.solvedQuestions)}`;
            bindLeaderboardPager(target, nextPage => practiceUserStatsView(userId, nextPage));
        } catch (error) { if (requestId === leaderboardRequestId) target.innerHTML = `<div class="empty-state"><h2>Không tải được thống kê</h2><p>${escapeHtml(error.message)}</p></div>`; }
    }

    function loginAccountMetrics(account, windowSeconds) {
        return `<div class="leaderboard-metrics"><div><b>${account.activeSessions}</b><span>Phiên còn hạn</span></div><div><b>${account.activeBrowsers}</b><span>Trình duyệt đã nhận diện</span></div><div><b>${account.recentBrowsers}</b><span>Trình duyệt hoạt động ${Math.round(windowSeconds / 60)} phút gần đây</span></div><div><b>${account.distinctIps}</b><span>IP khác nhau ở các phiên còn hạn</span></div></div>`;
    }
    function loginAlert(account) {
        if (account.recentBrowsers > 1) return '<span class="login-alert">Nhiều trình duyệt vừa hoạt động</span>';
        if (account.activeSessions > 1) return '<span class="state-tag">Nhiều phiên còn hạn</span>';
        return '<span class="state-tag">Không thấy nhiều phiên</span>';
    }
    async function loginSessionsView(userId = "", page = null) {
        setActiveNav("admin");
        if (state.user?.role !== "ADMIN") { errorView("Không có quyền truy cập", "Chỉ admin được xem và thu hồi phiên đăng nhập."); return; }
        const requestId = ++loginSessionsRequestId;
        const isDetail = Boolean(userId);
        const currentPage = page ?? (isDetail ? 0 : loginSessionsFilters.page);
        main.innerHTML = `<section class="leaderboard-page"><div class="page-heading"><div><p class="eyebrow">Admin · Bảo mật tài khoản</p><h1>Kiểm soát đăng nhập</h1></div><button class="button button-secondary" id="login-sessions-refresh">Làm mới</button></div><p class="leaderboard-note">Phiên còn hạn không có nghĩa là đang online. Cookie trình duyệt, IP và User-Agent chỉ là dấu hiệu; nhiều trình duyệt không chứng minh có nhiều máy. VPN, mạng dùng chung hoặc đổi trình duyệt có thể làm các dấu hiệu thay đổi.</p>${isDetail ? '<p><a class="button button-quiet" href="#/login-sessions">← Danh sách tài khoản</a></p>' : `<form class="catalog-toolbar" id="login-sessions-search"><input class="search-input" name="keyword" aria-label="Tìm tài khoản" placeholder="Tên hoặc mã sinh viên" maxlength="100" value="${escapeHtml(loginSessionsFilters.keyword)}"><label class="login-multiple-filter"><input type="checkbox" name="onlyMultiple" ${loginSessionsFilters.onlyMultiple ? "checked" : ""}> Chỉ tài khoản nhiều phiên còn hạn</label><button class="button button-primary">Lọc</button></form>`}<div id="login-sessions-content"><div class="communication-loading">Đang tải phiên đăng nhập…</div></div></section>`;
        const target = document.querySelector("#login-sessions-content");
        document.querySelector("#login-sessions-refresh").onclick = () => loginSessionsView(userId, currentPage);
        if (!isDetail) document.querySelector("#login-sessions-search").onsubmit = event => {
            event.preventDefault(); const form = new FormData(event.currentTarget);
            loginSessionsFilters.keyword = form.get("keyword").trim(); loginSessionsFilters.onlyMultiple = form.has("onlyMultiple"); loginSessionsFilters.page = 0; loginSessionsView();
        };
        try {
            const path = isDetail ? `/api/v1/admin/login-sessions/users/${encodeURIComponent(userId)}?page=${currentPage}&size=25`
                    : `/api/v1/admin/login-sessions?${new URLSearchParams({ page: currentPage, size: 25, keyword: loginSessionsFilters.keyword, onlyMultiple: loginSessionsFilters.onlyMultiple })}`;
            const result = await api(path);
            if (requestId !== loginSessionsRequestId || state.user?.role !== "ADMIN") return;
            if (!isDetail) {
                target.innerHTML = `<p class="leaderboard-note">Hoạt động gần đây: ${Math.round(result.recentWindowSeconds / 60)} phút. Bấm vào tài khoản để xem chi tiết; tài khoản chưa đăng nhập sẽ có 0 phiên.</p>${result.content.length ? `<div class="leaderboard-table-wrap"><table class="leaderboard-table"><caption>Tài khoản và phiên đăng nhập</caption><thead><tr><th scope="col">Tài khoản</th><th scope="col">Phiên còn hạn</th><th scope="col">Trình duyệt gần đây</th><th scope="col">IP</th><th scope="col">Hoạt động gần nhất</th><th scope="col">Dấu hiệu</th></tr></thead><tbody>${result.content.map(account => `<tr><th scope="row"><a class="leaderboard-user" href="#/login-sessions/users/${encodeURIComponent(account.userId)}"><b>${escapeHtml(account.displayName)}</b><small>${escapeHtml(account.studentCode)} · ${escapeHtml(account.role)} · ${escapeHtml(account.accountStatus)}</small></a></th><td>${account.activeSessions}${account.unknownBrowsers ? `<small class="leaderboard-student-code">${account.unknownBrowsers} phiên chưa ghi nhận trình duyệt</small>` : ""}</td><td>${account.recentBrowsers}</td><td>${account.distinctIps}</td><td>${escapeHtml(leaderboardDate(account.lastSeenAt))}</td><td>${loginAlert(account)}</td></tr>`).join("")}</tbody></table></div>` : '<div class="empty-state"><p>Không có tài khoản khớp bộ lọc.</p></div>'}${leaderboardPager(result)}`;
                bindLeaderboardPager(target, next => { loginSessionsFilters.page = next; loginSessionsView(); });
            } else {
                const account = result.account, sessions = result.sessions;
                const names = { ACTIVE: "Còn hạn", LOGOUT: "Đã đăng xuất", REVOKED: "Admin thu hồi", REPLACED: "Đăng nhập lại cùng trình duyệt", EXPIRED: "Hết hạn", SESSION_ENDED: "Phiên không còn", ACCOUNT_DISABLED: "Tài khoản bị vô hiệu hóa" };
                target.innerHTML = `<h2>${escapeHtml(account.displayName)} <small>${escapeHtml(account.studentCode)}</small></h2>${loginAlert(account)}${loginAccountMetrics(account, sessions.recentWindowSeconds)}<p class="leaderboard-note">Phiên trước khi bật theo dõi vẫn được giữ đăng nhập; thông tin trình duyệt/IP sẽ bổ sung khi phiên hoạt động trở lại. Lịch sử được giữ mặc định 90 ngày sau khi phiên kết thúc.</p><p><button class="button button-danger" id="revoke-all-logins" ${account.activeSessions ? "" : "disabled"}>Thu hồi tất cả phiên của tài khoản</button></p>${sessions.content.length ? `<div class="leaderboard-table-wrap"><table class="leaderboard-table"><caption>Phiên đăng nhập — IP và trình duyệt do server ghi nhận</caption><thead><tr><th scope="col">Trình duyệt</th><th scope="col">IP đầu / gần nhất</th><th scope="col">Bắt đầu phiên</th><th scope="col">Hoạt động gần nhất</th><th scope="col">Hết hạn</th><th scope="col">Trạng thái</th><th scope="col">Thao tác</th></tr></thead><tbody>${sessions.content.map(session => `<tr><th scope="row"><b>${escapeHtml(session.clientLabel)}</b><small class="leaderboard-student-code">${session.browserReference ? `Trình duyệt #${escapeHtml(session.browserReference)}` : "Chưa nhận diện"}${session.current ? " · Phiên admin hiện tại" : ""}</small><details class="login-client-details"><summary>User-Agent / thông tin ghi nhận</summary><p>${escapeHtml(session.userAgent || "Chưa ghi nhận")}</p><p>Ghi nhận từ ${escapeHtml(leaderboardDate(session.observedAt))}</p></details></th><td><code>${escapeHtml(session.firstIp || "Chưa ghi nhận")}</code><br><code>${escapeHtml(session.lastIp || "Chưa ghi nhận")}</code></td><td>${escapeHtml(leaderboardDate(session.loginAt))}</td><td>${escapeHtml(leaderboardDate(session.lastSeenAt))}</td><td>${escapeHtml(leaderboardDate(session.expiresAt))}</td><td>${escapeHtml(names[session.state] || session.state)}${session.endedAt ? `<small class="leaderboard-student-code">${escapeHtml(leaderboardDate(session.endedAt))}</small>` : ""}</td><td>${session.state === "ACTIVE" ? `<button class="button button-danger" data-revoke-login="${escapeHtml(session.id)}" data-current-login="${Boolean(session.current)}">Thu hồi</button>` : "—"}</td></tr>`).join("")}</tbody></table></div>` : '<div class="empty-state"><p>Chưa có phiên đăng nhập được ghi nhận.</p></div>'}${leaderboardPager(sessions)}`;
                bindLeaderboardPager(target, next => loginSessionsView(userId, next));
                document.querySelector("#revoke-all-logins").onclick = () => revokeLoginSession(userId, null, account.userId === state.user.id, currentPage);
                target.querySelectorAll("[data-revoke-login]").forEach(button => button.onclick = () => revokeLoginSession(userId, button.dataset.revokeLogin, button.dataset.currentLogin === "true", currentPage));
            }
        } catch (error) { if (requestId === loginSessionsRequestId) target.innerHTML = `<div class="empty-state"><h2>Không tải được phiên đăng nhập</h2><p>${escapeHtml(error.message)}</p></div>`; }
    }
    async function revokeLoginSession(userId, sessionId, current, page) {
        if (state.user?.role !== "ADMIN") return;
        const prompt = `${sessionId ? "Thu hồi phiên đăng nhập này?" : "Thu hồi tất cả phiên còn hạn của tài khoản này?"}${current ? " Thao tác này có thể đăng xuất cả phiên admin bạn đang dùng." : ""}`;
        if (!window.confirm(prompt)) return;
        try {
            await api(sessionId ? `/api/v1/admin/login-sessions/${encodeURIComponent(sessionId)}` : `/api/v1/admin/login-sessions/users/${encodeURIComponent(userId)}`, { method: "DELETE" });
            toast("Đã thu hồi phiên đăng nhập");
            if (current) { state.user = null; state.csrf = null; state.examAccess = {}; renderSession(); location.hash = "#/login"; }
            else await loginSessionsView(userId, page);
        } catch (error) { toast(error.message, "error"); }
    }

    async function render() {
        clearTimeout(pollTimer);
        if (authStatus !== "ready") {
            main.innerHTML = `<section class="empty-state"><h1>Chưa kiểm tra được phiên đăng nhập</h1><p>Kết nối tới máy chủ đang gián đoạn. Hãy thử lại; bạn chưa cần đăng nhập lại.</p><button class="button button-primary" id="retry-session">Thử lại</button></section>`;
            document.querySelector("#retry-session").onclick = initialize;
            return;
        }
        const [section, id, detailId] = route();
        if (section !== "leaderboards") leaderboardRequestId++;
        if (section !== "login-sessions") loginSessionsRequestId++;
        if (section === "home") homeView();
        else if (section === "login" || section === "register") authView(section);
        else if (section === "questions" && id) await questionView(decodeURIComponent(id));
        else if (section === "attempts") { location.hash = "#/catalog"; return; }
        else if (section === "exams" && id) await examSessionView(id);
        else if (section === "exams") await examsView();
        else if (section === "admin") await adminView(id ? decodeURIComponent(id) : "");
        else if (section === "leaderboards") await leaderboardView(id || "practice", detailId ? decodeURIComponent(detailId) : "");
        else if (section === "login-sessions") await loginSessionsView(id === "users" && detailId ? decodeURIComponent(detailId) : "");
        else await catalogView();
        main.focus({ preventScroll: true });
    }

    async function initialize() {
        authStatus = "checking";
        renderSession();
        try {
            state.user = await api("/api/v1/auth/me");
            authStatus = "ready";
            await loadCsrf();
        } catch (error) {
            if ((error.status === 401 && error.code === "AUTHENTICATION_REQUIRED")
                    || error.code === "ACCOUNT_NOT_APPROVED") {
                state.user = null;
                authStatus = "ready";
            } else {
                authStatus = "unavailable";
                renderSession();
                await render();
                return;
            }
        }
        renderSession();
        try { state.system = await api("/api/v1/system/info"); document.querySelector("#system-status").classList.add("online"); document.querySelector("#system-status").lastChild.textContent = " máy chấm sẵn sàng"; } catch (_) { document.querySelector("#system-status").lastChild.textContent = " máy chấm chưa phản hồi"; }
        await render();
    }

    window.addEventListener("hashchange", render);
    window.addEventListener("online", () => { if (authStatus === "unavailable") initialize(); });
    initialize();
})();
