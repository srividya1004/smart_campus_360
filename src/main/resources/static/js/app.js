const SmartCampusApp = (() => {
    let cachedUser = undefined;
    let csrfHeaderName = "X-XSRF-TOKEN";

    const ICONS = {
        brand: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 10v6M2 10l10-5 10 5-10 5z"/><path d="M6 12v5c3 3 9 3 12 0v-5"/></svg>`,
        dashboard: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/></svg>`,
        students: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>`,
        faculty: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>`,
        attendance: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg>`,
        timetable: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>`,
        exams: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>`,
        placement: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="7" width="20" height="14" rx="2"/><path d="M16 21V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v16"/></svg>`,
        notifications: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/></svg>`,
        successCenter: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="20" x2="18" y2="10"/><line x1="12" y1="20" x2="12" y2="4"/><line x1="6" y1="20" x2="6" y2="14"/></svg>`,
        leave: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>`,
        shield: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>`,
        layers: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="12 2 2 7 12 12 22 7 12 2"/><polyline points="2 17 12 22 22 17"/><polyline points="2 12 12 17 22 12"/></svg>`,
        building: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 21h18"/><path d="M5 21V7l8-4v18"/><path d="M19 21V11l-6-4"/><path d="M9 9v.01"/><path d="M9 12v.01"/><path d="M9 15v.01"/><path d="M9 18v.01"/></svg>`,
        login: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/><polyline points="10 17 15 12 10 7"/><line x1="15" y1="12" x2="3" y2="12"/></svg>`,
        logout: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/></svg>`,
        menu: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="18" x2="21" y2="18"/></svg>`,
        alert: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>`,
        check: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>`,
        backArrow: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/></svg>`
    };

    const UPCOMING_MODULES = [];

    function escapeHtml(value) {
        return String(value ?? "").replace(/[&<>"']/g, char => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        })[char]);
    }

    function normalizeExternalUrl(rawUrl) {
        let trimmed = String(rawUrl ?? "").trim();
        if (!trimmed) {
            return null;
        }
        if (/^\/\//.test(trimmed)) {
            trimmed = `https:${trimmed}`;
        } else if (/^\/+[a-z0-9.-]+\.[a-z]{2,}(\/|$)/i.test(trimmed)) {
            trimmed = `https://${trimmed.replace(/^\/+/, "")}`;
        } else if (!/^[a-zA-Z][a-zA-Z0-9+.-]*:/.test(trimmed)) {
            trimmed = `https://${trimmed.replace(/^\/+/, "")}`;
        }
        try {
            const parsed = new URL(trimmed);
            if (parsed.protocol === "http:" || parsed.protocol === "https:") {
                return parsed.toString();
            }
        } catch {
            return null;
        }
        return null;
    }

    function getInitials(nameOrUsername) {
        const cleaned = String(nameOrUsername ?? "").trim();
        if (!cleaned) return "SC";
        const parts = cleaned.split(/\s+/).filter(Boolean);
        if (parts.length === 1) {
            return parts[0].substring(0, 2).toUpperCase();
        }
        return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
    }

    function getCookie(name) {
        const prefix = `${name}=`;
        const parts = document.cookie ? document.cookie.split(";") : [];
        for (const rawPart of parts) {
            const part = rawPart.trim();
            if (part.startsWith(prefix)) {
                return decodeURIComponent(part.substring(prefix.length));
            }
        }
        return null;
    }

    async function ensureCsrfToken(forceRefresh = false) {
        const existingCookie = getCookie("XSRF-TOKEN");
        if (existingCookie && !forceRefresh) {
            return existingCookie;
        }
        const response = await fetch("/api/auth/csrf", {
            method: "GET",
            credentials: "same-origin"
        });
        if (!response.ok) {
            throw new Error("Unable to initialize CSRF protection");
        }
        const data = await response.json();
        if (data.headerName) {
            csrfHeaderName = data.headerName;
        }
        return getCookie("XSRF-TOKEN") || data.token;
    }

    async function apiFetch(url, options = {}) {
        const method = (options.method || "GET").toUpperCase();
        const headers = new Headers(options.headers || {});
        const isMutating = !["GET", "HEAD", "OPTIONS", "TRACE"].includes(method);

        if (isMutating) {
            const token = await ensureCsrfToken();
            if (token && !headers.has(csrfHeaderName)) {
                headers.set(csrfHeaderName, token);
            }
        }

        if (options.body && !headers.has("Content-Type")) {
            headers.set("Content-Type", "application/json");
        }

        return fetch(url, {
            ...options,
            method,
            headers,
            credentials: "same-origin"
        });
    }

    async function extractErrorMessage(response, fallback) {
        const text = await response.text();
        if (!text) {
            return fallback;
        }
        try {
            const payload = JSON.parse(text);
            if (payload.fieldErrors) {
                const details = Object.values(payload.fieldErrors).join("; ");
                if (details) {
                    return details;
                }
            }
            return payload.message || fallback;
        } catch {
            return text;
        }
    }

    async function fetchCurrentUser(force = false) {
        if (cachedUser !== undefined && !force) {
            return cachedUser;
        }
        try {
            const response = await fetch("/api/auth/me", {
                method: "GET",
                credentials: "same-origin"
            });
            if (!response.ok) {
                cachedUser = null;
                return null;
            }
            cachedUser = await response.json();
            return cachedUser;
        } catch {
            cachedUser = null;
            return null;
        }
    }

    async function login(username, password, role) {
        const response = await apiFetch("/api/auth/login", {
            method: "POST",
            body: JSON.stringify({ username, password, role })
        });
        if (!response.ok) {
            throw new Error(await extractErrorMessage(response, "Invalid username or password"));
        }
        cachedUser = await response.json();
        return cachedUser;
    }

    async function logout(redirectUrl = "/login.html") {
        try {
            await apiFetch("/api/auth/logout", { method: "POST" });
        } finally {
            cachedUser = null;
            window.location.href = redirectUrl;
        }
    }

    function roleBadgeClass(role) {
        if (role === "ADMIN") return "role-badge";
        if (role === "FACULTY") return "role-badge role-faculty";
        if (role === "STUDENT") return "role-badge role-student";
        return "role-badge role-guest";
    }

    function showAlert(elementId, type, message, dismissible = true) {
        const el = document.getElementById(elementId);
        if (!el) return;
        const icon = type === "success" ? ICONS.check : ICONS.alert;
        el.className = `alert alert-${type}`;
        el.innerHTML = `
            <span class="alert-content">${icon}<span>${escapeHtml(message)}</span></span>
            ${dismissible ? `<button type="button" class="alert-close" aria-label="Dismiss">&times;</button>` : ""}
        `;
        el.classList.remove("hidden");
        if (dismissible) {
            el.querySelector(".alert-close")?.addEventListener("click", () => hideAlert(elementId));
        }
    }

    function hideAlert(elementId) {
        const el = document.getElementById(elementId);
        if (!el) return;
        el.innerHTML = "";
        el.classList.add("hidden");
    }

    function renderShell({ activePage, title, subtitle, breadcrumb = "Smart Campus 360", user }) {
        const sidebarEl = document.getElementById("appSidebar");
        const topbarEl = document.getElementById("appTopbar");
        const backdropEl = document.getElementById("sidebarBackdrop");

        const canAccessStudents = user && (user.role === "ADMIN" || user.role === "FACULTY");

        if (sidebarEl) {
            const studentNav = canAccessStudents
                ? `<a href="/students.html" class="nav-link ${activePage === "students" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.students}<span>Student Management</span></span>
                        <span class="nav-pill">${user.role === "ADMIN" ? "CRUD" : "View"}</span>
                   </a>`
                : user
                    ? ""
                    : `<a href="/login.html" class="nav-link">
                            <span class="nav-link-main">${ICONS.students}<span>Student Management</span></span>
                            <span class="nav-pill">Sign in</span>
                       </a>`;

            const facultyNav = canAccessStudents
                ? `<a href="/faculty.html" class="nav-link ${activePage === "faculty" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.faculty}<span>Faculty Management</span></span>
                        <span class="nav-pill">${user.role === "ADMIN" ? "CRUD" : "View"}</span>
                   </a>`
                : user
                    ? ""
                    : `<a href="/login.html" class="nav-link">
                            <span class="nav-link-main">${ICONS.faculty}<span>Faculty Management</span></span>
                            <span class="nav-pill">Sign in</span>
                       </a>`;

            const attendanceNav = user
                ? `<a href="/attendance.html" class="nav-link ${activePage === "attendance" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.attendance}<span>Attendance</span></span>
                        <span class="nav-pill">${user.role === "STUDENT" ? "Mine" : (user.role === "ADMIN" ? "Manage" : "Mark")}</span>
                   </a>`
                : `<a href="/login.html" class="nav-link">
                        <span class="nav-link-main">${ICONS.attendance}<span>Attendance</span></span>
                        <span class="nav-pill">Sign in</span>
                   </a>`;

            const timetableNav = user
                ? `<a href="/timetable.html" class="nav-link ${activePage === "timetable" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.timetable}<span>Timetable</span></span>
                        <span class="nav-pill">${user.role === "ADMIN" ? "CRUD" : "View"}</span>
                   </a>`
                : `<a href="/login.html" class="nav-link">
                        <span class="nav-link-main">${ICONS.timetable}<span>Timetable</span></span>
                        <span class="nav-pill">Sign in</span>
                   </a>`;

            const examsNav = user
                ? `<a href="/examinations.html" class="nav-link ${activePage === "examinations" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.exams}<span>Examinations</span></span>
                        <span class="nav-pill">${user.role === "STUDENT" ? "Results" : (user.role === "ADMIN" ? "Manage" : "Marks")}</span>
                   </a>`
                : `<a href="/login.html" class="nav-link">
                        <span class="nav-link-main">${ICONS.exams}<span>Examinations</span></span>
                        <span class="nav-pill">Sign in</span>
                   </a>`;

            const placementsNav = user && (user.role === "ADMIN" || user.role === "STUDENT")
                ? `<a href="/placements.html" class="nav-link ${activePage === "placements" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.placement}<span>Placements</span></span>
                        <span class="nav-pill">${user.role === "ADMIN" ? "Manage" : "Apply"}</span>
                   </a>`
                : user
                    ? ""
                    : `<a href="/login.html" class="nav-link">
                            <span class="nav-link-main">${ICONS.placement}<span>Placements</span></span>
                            <span class="nav-pill">Sign in</span>
                       </a>`;

            const placementGapNav = user
                ? `<a href="/placement-gap.html" class="nav-link ${activePage === "placement-gap" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.layers}<span>Gap Analyzer &amp; Prep</span></span>
                        <span class="nav-pill">${user.role === "STUDENT" ? "Analyze" : "Skills"}</span>
                   </a>`
                : `<a href="/login.html" class="nav-link">
                        <span class="nav-link-main">${ICONS.layers}<span>Gap Analyzer &amp; Prep</span></span>
                        <span class="nav-pill">Sign in</span>
                   </a>`;

            const challengesNav = user
                ? `<a href="/challenges.html" class="nav-link ${activePage === "challenges" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.check}<span>Skill Challenges</span></span>
                        <span class="nav-pill">${user.role === "STUDENT" ? "Practice" : "Curate"}</span>
                   </a>`
                : `<a href="/login.html" class="nav-link">
                        <span class="nav-link-main">${ICONS.check}<span>Skill Challenges</span></span>
                        <span class="nav-pill">Sign in</span>
                   </a>`;

            const notificationsNav = user
                ? `<a href="/notifications.html" class="nav-link ${activePage === "notifications" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.notifications}<span>Notifications</span></span>
                        <span class="nav-pill">${user.role === "ADMIN" ? "Manage" : "Feed"}</span>
                   </a>`
                : `<a href="/login.html" class="nav-link">
                        <span class="nav-link-main">${ICONS.notifications}<span>Notifications</span></span>
                        <span class="nav-pill">Sign in</span>
                   </a>`;

            const successCenterNav = user && (user.role === "ADMIN" || user.role === "STUDENT")
                ? `<a href="/success-center.html" class="nav-link ${activePage === "success-center" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.successCenter}<span>Success Center</span></span>
                        <span class="nav-pill">${user.role === "ADMIN" ? "Inspect" : "Mine"}</span>
                   </a>`
                : user
                    ? ""
                    : `<a href="/login.html" class="nav-link">
                            <span class="nav-link-main">${ICONS.successCenter}<span>Success Center</span></span>
                            <span class="nav-pill">Sign in</span>
                       </a>`;

            const leaveNav = user
                ? `<a href="/leave.html" class="nav-link ${activePage === "leave" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.leave}<span>Leave Management</span></span>
                        <span class="nav-pill">${user.role === "ADMIN" ? "Review" : "Apply"}</span>
                   </a>`
                : `<a href="/login.html" class="nav-link">
                        <span class="nav-link-main">${ICONS.leave}<span>Leave Management</span></span>
                        <span class="nav-pill">Sign in</span>
                   </a>`;

            const plannedSection = UPCOMING_MODULES.length > 0
                ? `<div class="nav-section-label">Roadmap (Phase 2)</div>
                   <nav class="nav-list">
                       ${UPCOMING_MODULES.map(mod => `
                           <div class="nav-link is-muted" title="Planned for Phase 2">
                               <span class="nav-link-main">${ICONS[mod.icon]}<span>${escapeHtml(mod.name)}</span></span>
                               <span class="nav-pill">Soon</span>
                           </div>
                       `).join("")}
                   </nav>`
                : "";

            const displayName = user ? (user.fullName || user.username) : "Guest";
            const authFooter = user
                ? `<div class="sidebar-user-card">
                        <div class="avatar-circle">${escapeHtml(getInitials(displayName))}</div>
                        <div style="min-width: 0;">
                            <div class="sidebar-user-name">${escapeHtml(displayName)}</div>
                            <div class="sidebar-user-meta">@${escapeHtml(user.username)} &middot; ${escapeHtml(user.role)}</div>
                        </div>
                   </div>
                   <button type="button" class="btn btn-secondary" style="width: 100%;" id="sidebarLogoutBtn">
                        ${ICONS.logout}<span>Sign Out</span>
                   </button>`
                : `<a href="/login.html" class="btn" style="width: 100%;">
                        ${ICONS.login}<span>Sign In</span>
                   </a>`;

            sidebarEl.innerHTML = `
                <a href="/index.html" class="sidebar-brand">
                    <div class="brand-mark">${ICONS.brand}</div>
                    <div>
                        <div class="brand-title">Smart Campus 360</div>
                        <div class="brand-subtitle">University Platform</div>
                    </div>
                </a>

                <div class="nav-section-label">Active Workspace</div>
                <nav class="nav-list">
                    <a href="/index.html" class="nav-link ${activePage === "home" ? "active" : ""}">
                        <span class="nav-link-main">${ICONS.dashboard}<span>Dashboard</span></span>
                    </a>
                    ${studentNav}
                    ${facultyNav}
                    ${attendanceNav}
                    ${timetableNav}
                    ${examsNav}
                    ${placementsNav}
                    ${placementGapNav}
                    ${challengesNav}
                    ${notificationsNav}
                    ${successCenterNav}
                    ${leaveNav}
                </nav>

                ${plannedSection}

                <div class="sidebar-footer">
                    ${authFooter}
                </div>
            `;
        }

        if (topbarEl) {
            const displayName = user ? (user.fullName || user.username) : "Guest Session";
            const authControls = user
                ? `<div class="user-pill">
                        <span class="avatar-circle avatar-soft">${escapeHtml(getInitials(displayName))}</span>
                        <span>${escapeHtml(displayName)}</span>
                        <span class="${roleBadgeClass(user.role)}">${escapeHtml(user.role)}</span>
                   </div>
                   <button type="button" class="btn btn-outline btn-sm" id="topbarLogoutBtn">
                        ${ICONS.logout}<span>Sign Out</span>
                   </button>`
                : `<div class="user-pill">
                        <span class="avatar-circle avatar-soft">?</span>
                        <span>${escapeHtml(displayName)}</span>
                        <span class="role-badge role-guest">Guest</span>
                   </div>
                   <a href="/login.html" class="btn btn-sm">
                        ${ICONS.login}<span>Sign In</span>
                   </a>`;

            const backBtnHtml = activePage && activePage !== "home"
                ? `<button type="button" class="topbar-back-btn" id="topbarBackBtn" title="Go back to previous page or dashboard" aria-label="Go back">
                        ${ICONS.backArrow}
                        <span>Back</span>
                   </button>`
                : "";

            topbarEl.innerHTML = `
                <div class="topbar-left">
                    <button type="button" class="menu-toggle" id="menuToggleBtn" aria-label="Toggle navigation">
                        ${ICONS.menu}
                    </button>
                    ${backBtnHtml}
                    <div>
                        <div class="topbar-breadcrumb">${escapeHtml(breadcrumb)}</div>
                        <div class="topbar-title">${escapeHtml(title)}</div>
                        <div class="topbar-subtitle">${escapeHtml(subtitle)}</div>
                    </div>
                </div>
                <div class="topbar-right">
                    ${authControls}
                </div>
            `;
        }

        const goBack = () => {
            if (window.history.length > 1 && document.referrer) {
                try {
                    const refUrl = new URL(document.referrer);
                    if (refUrl.origin === window.location.origin && refUrl.pathname !== window.location.pathname) {
                        window.history.back();
                        return;
                    }
                } catch (_) {
                    // Fallback to dashboard
                }
            }
            window.location.href = "/index.html";
        };

        const toggleMenu = (forceOpen) => {
            if (!sidebarEl || !backdropEl) return;
            const shouldOpen = typeof forceOpen === "boolean" ? forceOpen : !sidebarEl.classList.contains("open");
            sidebarEl.classList.toggle("open", shouldOpen);
            backdropEl.classList.toggle("open", shouldOpen);
        };

        document.getElementById("menuToggleBtn")?.addEventListener("click", () => toggleMenu());
        document.getElementById("topbarBackBtn")?.addEventListener("click", goBack);
        backdropEl?.addEventListener("click", () => toggleMenu(false));
        document.getElementById("sidebarLogoutBtn")?.addEventListener("click", () => logout());
        document.getElementById("topbarLogoutBtn")?.addEventListener("click", () => logout());
    }

    function goBack() {
        if (window.history.length > 1 && document.referrer) {
            try {
                const refUrl = new URL(document.referrer);
                if (refUrl.origin === window.location.origin && refUrl.pathname !== window.location.pathname) {
                    window.history.back();
                    return;
                }
            } catch (_) {
                // Fallback to dashboard
            }
        }
        window.location.href = "/index.html";
    }

    return {
        ICONS,
        escapeHtml,
        normalizeExternalUrl,
        getInitials,
        ensureCsrfToken,
        apiFetch,
        extractErrorMessage,
        fetchCurrentUser,
        login,
        logout,
        showAlert,
        hideAlert,
        renderShell,
        goBack
    };
})();
