(function () {
  var PROFILES = [
    {
      name: "Aaditya S.",
      usn: "1BY***01",
      overall: 84,
      badge: "WATCH",
      headline: "1 below 85% • All ≥ 75%",
      syncTime: "2m ago",
      excludedZero: 1,
      subjects: [
        { short: "ML", pct: 78 },
        { short: "RM & IPR", pct: 86 },
        { short: "SEPM", pct: 88 },
        { short: "DCN", pct: 81 },
        { short: "Blockchain", pct: 85 },
        { short: "ML Lab", pct: 92 }
      ],
      schedule: {
        MON: [
          { code: "BAI503", name: "ML", room: "C-304", time: "9:00 AM – 9:55 AM", status: "LIVE NOW", att: 78, pct: 62 },
          { code: "BCS502", name: "DCN", room: "C-304", time: "9:55 AM – 10:50 AM", status: "UP NEXT", att: 81 },
          { code: "BCS501", name: "SEPM", room: "C-208", time: "11:05 AM – 12:00 PM", status: "LATER", att: 88 }
        ],
        TUE: [
          { code: "BRM557", name: "RM & IPR", room: "B-102", time: "9:00 AM – 9:55 AM", status: "UP NEXT", att: 86 },
          { code: "BAI504L", name: "ML Lab", room: "AIML Lab 2", time: "11:05 AM – 12:55 PM", status: "LAB", att: 92 }
        ],
        WED: [
          { code: "BCS501", name: "SEPM", room: "C-208", time: "9:55 AM – 10:50 AM", status: "UP NEXT", att: 88 },
          { code: "BCS515B", name: "Blockchain", room: "C-305", time: "1:45 PM – 2:40 PM", status: "LATER", att: 85 }
        ]
      }
    },
    {
      name: "Sharath M.",
      usn: "1BY***45",
      overall: 68,
      badge: "SHORTAGE",
      headline: "2 in shortage (<75%)",
      syncTime: "11m ago",
      excludedZero: 0,
      subjects: [
        { short: "ML", pct: 58 },
        { short: "DCN", pct: 64 },
        { short: "SEPM", pct: 76 },
        { short: "RM & IPR", pct: 79 },
        { short: "Blockchain", pct: 80 },
        { short: "ML Lab", pct: 89 }
      ],
      schedule: {
        MON: [
          { code: "BCS502", name: "DCN", room: "A-201", time: "9:00 AM – 9:55 AM", status: "LIVE NOW", att: 64, pct: 48 },
          { code: "BAI503", name: "ML", room: "A-201", time: "9:55 AM – 10:50 AM", status: "UP NEXT", att: 58 }
        ],
        TUE: [
          { code: "BCS501", name: "SEPM", room: "C-109", time: "11:05 AM – 12:00 PM", status: "UP NEXT", att: 76 }
        ],
        WED: [
          { code: "BAI504L", name: "ML Lab", room: "Lab 1", time: "1:45 PM – 3:35 PM", status: "LAB", att: 89 }
        ]
      }
    },
    {
      name: "Pooja R.",
      usn: "1BY***89",
      overall: 91,
      badge: "ON TRACK",
      headline: "All subjects ≥ 85%",
      syncTime: "Just now",
      excludedZero: 0,
      subjects: [
        { short: "SEPM", pct: 94 },
        { short: "ML", pct: 89 },
        { short: "DCN", pct: 92 },
        { short: "RM & IPR", pct: 88 },
        { short: "Blockchain", pct: 90 },
        { short: "ML Lab", pct: 96 }
      ],
      schedule: {
        MON: [
          { code: "BCS501", name: "SEPM", room: "D-105", time: "9:00 AM – 9:55 AM", status: "LIVE NOW", att: 94, pct: 75 },
          { code: "BCS515B", name: "Blockchain", room: "D-105", time: "11:05 AM – 12:00 PM", status: "UP NEXT", att: 90 }
        ],
        TUE: [
          { code: "BAI503", name: "ML", room: "D-105", time: "9:55 AM – 10:50 AM", status: "UP NEXT", att: 89 }
        ],
        WED: [
          { code: "BCS502", name: "DCN", room: "D-105", time: "9:00 AM – 9:55 AM", status: "UP NEXT", att: 92 }
        ]
      }
    }
  ];

  var DEFAULT_IA = [
    { name: "SEPM", max: 40, reduced: 30, marks: [34, 28, 37] },
    { name: "DCN", max: 40, reduced: 20, marks: [25, 36, 32] }
  ];

  var THEMES = ["dark", "amoled", "light"];
  var THEME_ICONS = { dark: "dark_mode", amoled: "contrast", light: "light_mode" };
  var AUTO_SLIDE_MS = 3800;

  function statusColor(pct, threshold) {
    if (pct >= threshold) return "#16a34a";
    if (pct >= 75) return "#d97706";
    return "#dc2626";
  }

  function statusSoftBg(pct, threshold) {
    if (pct >= threshold) return "rgba(22, 163, 74, 0.2)";
    if (pct >= 75) return "rgba(217, 119, 6, 0.2)";
    return "rgba(220, 38, 38, 0.2)";
  }

  function ringSvg(radius, stroke, pct, color, trackColor, halo) {
    var size = (radius + stroke + (halo ? 4 : 1)) * 2;
    var c = size / 2;
    var circ = 2 * Math.PI * radius;
    var offset = circ * (1 - Math.max(0, Math.min(100, pct)) / 100);
    return (
      '<svg class="bcp-ring-svg" viewBox="0 0 ' + size + " " + size + '">' +
      '<circle cx="' + c + '" cy="' + c + '" r="' + radius + '" fill="none" stroke="' + trackColor + '" stroke-width="' + stroke + '"/>' +
      (halo
        ? '<circle cx="' + c + '" cy="' + c + '" r="' + radius + '" fill="none" stroke="' + color + '" stroke-opacity="0.22" stroke-width="' + (stroke + 4) + '" stroke-linecap="round" stroke-dasharray="' + circ.toFixed(1) + '" stroke-dashoffset="' + offset.toFixed(1) + '"/>'
        : "") +
      '<circle cx="' + c + '" cy="' + c + '" r="' + radius + '" fill="none" stroke="' + color + '" stroke-width="' + stroke + '" stroke-linecap="round" stroke-dasharray="' + circ.toFixed(1) + '" stroke-dashoffset="' + offset.toFixed(1) + '"/>' +
      "</svg>"
    );
  }

  function auroraWavesSvg() {
    return (
      '<svg class="bcp-hero-waves" viewBox="0 0 320 260" preserveAspectRatio="none">' +
      '<path d="M-20,76 C95,12 200,175 340,66" fill="none" stroke="#ffffff" stroke-opacity="0.08" stroke-width="26" stroke-linecap="round"/>' +
      '<path d="M-20,132 C110,58 215,215 340,118" fill="none" stroke="#ffffff" stroke-opacity="0.06" stroke-width="22" stroke-linecap="round"/>' +
      '<path d="M-20,190 C105,124 220,248 340,168" fill="none" stroke="#ffffff" stroke-opacity="0.045" stroke-width="18" stroke-linecap="round"/>' +
      "</svg>"
    );
  }

  function statusBarHtml(clockText) {
    return (
      '<div class="bcp-statusbar">' +
      '<span class="bcp-clock">' + clockText + "</span>" +
      '<div class="bcp-punch-pill"></div>' +
      '<div class="bcp-statusbar-icons">' +
      '<span class="material-symbols-outlined">wifi</span>' +
      '<span class="material-symbols-outlined">signal_cellular_alt</span>' +
      '<span class="material-symbols-outlined">battery_full</span>' +
      "</div>" +
      "</div>"
    );
  }

  function calcBestTwo(subj) {
    var indexed = subj.marks.map(function (v, idx) {
      return { val: Math.max(0, Math.min(subj.max, Number(v) || 0)), idx: idx };
    });
    var sorted = indexed.slice().sort(function (a, b) {
      return b.val - a.val;
    });
    var bestIdx = [sorted[0].idx, sorted[1].idx];
    var droppedIdx = sorted[2].idx;
    var bestSum = sorted[0].val + sorted[1].val;
    var exact = (bestSum / (subj.max * 2)) * subj.reduced;
    return {
      bestIdx: bestIdx,
      droppedIdx: droppedIdx,
      bestA: sorted[0].val,
      bestB: sorted[1].val,
      exact: exact,
      rounded: Math.round(exact)
    };
  }

  function mountPreview(container) {
    var state = {
      profileIdx: 0,
      themeIdx: 0,
      screen: container.getAttribute("data-initial-screen") || "home",
      slideIdx: 0,
      day: "MON",
      lockRedacted: false,
      threshold: 85,
      hz: "Auto",
      iaSubjects: DEFAULT_IA.map(function (s) {
        return { name: s.name, max: s.max, reduced: s.reduced, marks: s.marks.slice() };
      }),
      settingsOpen: false,
      carouselTimer: null,
      loadingTimer: null
    };

    var now = new Date();
    var hh = String(now.getHours()).padStart(2, "0");
    var mm = String(now.getMinutes()).padStart(2, "0");
    var clockStr = hh + ":" + mm;

    container.classList.add("bcp-preview-root");
    container.innerHTML =
      '<div class="bcp-phone-frame">' +
      '  <div class="bcp-phone-screen" data-bcp-theme="dark">' +
      '    <div class="bcp-screen-body">' +
      '      <div class="bcp-view" data-view="home"></div>' +
      '      <div class="bcp-view" data-view="loading">' +
      '        <div class="bcp-loading-box">' +
      '          <div class="bcp-spinner"></div>' +
      '          <div style="font-size:13px;font-weight:800;">Logging into BMSIT Contineo…</div>' +
      '          <div style="font-size:9.5px;color:rgba(255,255,255,0.72);" class="bcp-loading-step">Step 1/3 • Filling USN &amp; putdate() DOB</div>' +
      '          <div style="font-size:8.5px;color:#38ef7d;background:rgba(56,239,125,0.14);padding:4px 10px;border-radius:999px;">AES-256 Keystore • 1280px Desktop</div>' +
      "        </div>" +
      "      </div>" +
      '      <div class="bcp-view" data-view="schedule"></div>' +
      '      <div class="bcp-view" data-view="ia"></div>' +
      '      <div class="bcp-view" data-view="notif"></div>' +
      "    </div>" +
      '    <div class="bcp-sheet-backdrop" data-settings-backdrop></div>' +
      '    <div class="bcp-gesture-bar"><span></span></div>' +
      "  </div>" +
      "</div>" +
      '<div class="bcp-screen-tabs" role="tablist" aria-label="App interface screens">' +
      '  <button type="button" class="bcp-screen-tab" data-tab="home"><span class="material-symbols-outlined">home</span>Home</button>' +
      '  <button type="button" class="bcp-screen-tab" data-tab="schedule"><span class="material-symbols-outlined">calendar_month</span>Schedule</button>' +
      '  <button type="button" class="bcp-screen-tab" data-tab="ia"><span class="material-symbols-outlined">calculate</span>IA Marks</button>' +
      '  <button type="button" class="bcp-screen-tab" data-tab="notif"><span class="material-symbols-outlined">notifications</span>Notification</button>' +
      '  <button type="button" class="bcp-screen-tab" data-tab="settings"><span class="material-symbols-outlined">tune</span>Settings</button>' +
      "</div>";

    var screenEl = container.querySelector(".bcp-phone-screen");
    var homeView = container.querySelector('[data-view="home"]');
    var loadingStepEl = container.querySelector(".bcp-loading-step");
    var scheduleView = container.querySelector('[data-view="schedule"]');
    var iaView = container.querySelector('[data-view="ia"]');
    var notifView = container.querySelector('[data-view="notif"]');
    var settingsBackdrop = container.querySelector("[data-settings-backdrop]");

    function renderHome() {
      var p = PROFILES[state.profileIdx];
      var color = statusColor(p.overall, state.threshold);
      var sortedLowest = p.subjects.slice().sort(function (a, b) {
        return a.pct - b.pct;
      });
      var lowest = sortedLowest[0];
      var firstClass = p.schedule.MON[0];
      var nextClass = p.schedule.MON[1];

      var donutHtml = p.subjects
        .map(function (s) {
          var dc = statusColor(s.pct, state.threshold);
          return (
            '<div class="bcp-donut-tile">' +
            '  <div class="bcp-donut-svg-wrap">' +
            ringSvg(16, 4, s.pct, dc, "var(--bcp-track)", false) +
            '    <span class="bcp-donut-num" style="color:' + dc + ';">' + s.pct + "</span>" +
            "  </div>" +
            '  <span class="bcp-donut-name">' + s.short + "</span>" +
            "</div>"
          );
        })
        .join("");

      homeView.innerHTML =
        '<div class="bcp-hero">' +
        auroraWavesSvg() +
        statusBarHtml(clockStr) +
        '  <div class="bcp-topbar">' +
        '    <button type="button" class="bcp-brand-btn" data-action="cycle-profile" title="Switch student profile">' +
        '      <div class="bcp-emblem-wrap">' +
        ringSvg(16.5, 2.2, p.overall, color, "rgba(255,255,255,0.22)", false) +
        '        <img class="bcp-emblem-img" src="assets/bms25_emblem.png" alt="BMSIT CP"/>' +
        "      </div>" +
        '      <div class="bcp-brand-text">' +
        '        <div class="bcp-brand-title">BMSIT CP</div>' +
        '        <div class="bcp-brand-sub"><span>' + p.name + " • " + PROFILES.length + ' Accts</span><span class="material-symbols-outlined">keyboard_arrow_down</span></div>' +
        "      </div>" +
        "    </button>" +
        '    <div class="bcp-util-row">' +
        '      <button type="button" class="bcp-icon-btn" data-action="open-notif" title="Preview notification shade"><span class="material-symbols-outlined">notifications</span></button>' +
        '      <button type="button" class="bcp-icon-btn" data-action="cycle-theme" title="Cycle Dark / AMOLED / Light theme"><span class="material-symbols-outlined">' + THEME_ICONS[THEMES[state.themeIdx]] + "</span></button>" +
        '      <button type="button" class="bcp-icon-btn" data-action="open-settings" title="Settings"><span class="material-symbols-outlined">settings</span></button>' +
        "    </div>" +
        "  </div>" +
        '  <button type="button" class="bcp-gauge-card" data-action="login">' +
        '    <div class="bcp-ring-box">' +
        ringSvg(25, 5.5, p.overall, color, "rgba(255,255,255,0.22)", true) +
        '      <div class="bcp-ring-label"><span class="bcp-ring-pct">' + p.overall + '%</span><span class="bcp-ring-avg">AVG</span></div>' +
        "    </div>" +
        '    <div class="bcp-gauge-info">' +
        '      <div class="bcp-gauge-meta">' +
        '        <span class="bcp-status-pill">' + p.badge + "</span>" +
        '        <span class="bcp-sync-time">' + p.syncTime + "</span>" +
        "      </div>" +
        '      <div class="bcp-gauge-headline">' + p.headline + "</div>" +
        '      <div class="bcp-gauge-sub">Lowest: ' + lowest.short + " (" + lowest.pct + "%)</div>" +
        "    </div>" +
        "  </button>" +
        '  <div class="bcp-hero-actions">' +
        '    <button type="button" class="bcp-login-btn" data-action="login">' +
        '      <svg width="13" height="13" viewBox="0 0 24 24" fill="#0f172a"><path d="M13 2L4 14h7l-1 8 9-12h-7l1-8z"/></svg>' +
        "      <span>LOGIN NOW</span>" +
        "    </button>" +
        '    <a class="bcp-portal-btn" href="https://student.bmsit.ac.in" target="_blank" rel="noopener"><span>Portal</span><span class="material-symbols-outlined">open_in_new</span></a>' +
        "  </div>" +
        "</div>" +
        '<div class="bcp-bento-stack">' +
        '  <div class="bcp-carousel">' +
        '    <div class="bcp-carousel-viewport">' +
        '      <div class="bcp-carousel-track" style="transform:translateX(-' + state.slideIdx * 50 + '%);">' +
        '        <button type="button" class="bcp-banner-slide bcp-banner-slide--schedule" data-action="open-schedule">' +
        '          <svg class="bcp-banner-decor" viewBox="0 0 280 98" preserveAspectRatio="none"><circle cx="262" cy="18" r="52" fill="#8b5cf6" fill-opacity="0.14"/><circle cx="235" cy="96" r="34" fill="#8b5cf6" fill-opacity="0.09"/></svg>' +
        '          <div class="bcp-banner-top">' +
        '            <div class="bcp-banner-badges"><span class="bcp-micro-badge bcp-micro-badge--accent">' + firstClass.status + '</span><span class="bcp-banner-next">21m left</span></div>' +
        '            <span class="bcp-banner-att" style="color:' + statusColor(firstClass.att, state.threshold) + ';">' + firstClass.att + "% Attd</span>" +
        "          </div>" +
        '          <div class="bcp-banner-title">' + firstClass.name + " (" + firstClass.code + ")</div>" +
        '          <div class="bcp-banner-meta">Room ' + firstClass.room + (nextClass ? " • Up Next: " + nextClass.name + " @ 9:55 AM" : "") + "</div>" +
        '          <div class="bcp-banner-progress"><span style="width:' + (firstClass.pct || 50) + '%;"></span></div>' +
        "        </button>" +
        '        <button type="button" class="bcp-banner-slide bcp-banner-slide--ia" data-action="open-ia">' +
        '          <svg class="bcp-banner-decor" viewBox="0 0 280 98" preserveAspectRatio="none"><circle cx="255" cy="84" r="50" fill="#16a34a" fill-opacity="0.14"/><path d="M-10,82 C85,36 168,100 292,26" fill="none" stroke="#16a34a" stroke-opacity="0.1" stroke-width="14" stroke-linecap="round"/></svg>' +
        '          <div class="bcp-ia-row">' +
        '            <div class="bcp-ia-copy">' +
        '              <div class="bcp-banner-badges"><span class="bcp-micro-badge bcp-micro-badge--green">OFFLINE TOOL</span><span class="material-symbols-outlined" style="font-size:13px;color:var(--bcp-accent);">calculate</span></div>' +
        '              <div class="bcp-banner-title">IA Marks Converter</div>' +
        '              <div class="bcp-banner-meta" style="white-space:normal;line-height:1.25;margin-top:2px;">Best 2 of 3 • Contineo subjects &amp; custom scale.</div>' +
        "            </div>" +
        '            <div class="bcp-ia-side">' +
        '              <div class="bcp-ia-graphic"><span class="bcp-ia-bar bcp-ia-bar--1"></span><span class="bcp-ia-bar bcp-ia-bar--2"></span><span class="bcp-ia-bar bcp-ia-bar--3"></span></div>' +
        '              <span class="bcp-open-chip">Open →</span>' +
        "            </div>" +
        "          </div>" +
        "        </button>" +
        "      </div>" +
        "    </div>" +
        '    <div class="bcp-dots">' +
        '      <button type="button" class="bcp-dot' + (state.slideIdx === 0 ? " is-active" : "") + '" data-slide="0" aria-label="Show Class Schedule banner"><span class="bcp-dot-fill"></span></button>' +
        '      <button type="button" class="bcp-dot' + (state.slideIdx === 1 ? " is-active" : "") + '" data-slide="1" aria-label="Show IA Marks Converter banner"><span class="bcp-dot-fill"></span></button>' +
        "    </div>" +
        "  </div>" +
        '  <div class="bcp-card">' +
        '    <div class="bcp-card-head">' +
        '      <span class="bcp-card-title">Subject Mini-Donuts</span>' +
        '      <button type="button" class="bcp-card-action" data-action="login">Sync ↻</button>' +
        "    </div>" +
        '    <div class="bcp-donuts-grid">' + donutHtml + "</div>" +
        (p.excludedZero > 0
          ? '<div class="bcp-excluded-note">' + p.excludedZero + " at 0% excluded from avg</div>"
          : "") +
        "  </div>" +
        "</div>" +
        '<div class="bcp-dock">' +
        '  <div class="bcp-dock-row">' +
        '    <a class="bcp-dock-btn" href="https://bmsit-cp-web.vercel.app" target="_blank" rel="noopener"><span class="material-symbols-outlined">language</span>Website</a>' +
        '    <a class="bcp-dock-btn bcp-dock-btn--wa" href="https://github.com/adityasing9/BMSIT-CP/releases/latest" target="_blank" rel="noopener"><span class="material-symbols-outlined">share</span>Share</a>' +
        '    <button type="button" class="bcp-dock-btn" data-action="open-schedule"><span class="material-symbols-outlined">schedule</span>Timetable</button>' +
        "  </div>" +
        '  <div class="bcp-vault-foot"><span class="material-symbols-outlined">lock</span><span>AES-256 On-Device Vault • Auto Attendance &amp; Timetable</span></div>' +
        "</div>";

      restartCarouselProgress();
    }

    function renderSchedule() {
      var p = PROFILES[state.profileIdx];
      var days = Object.keys(p.schedule);
      if (days.indexOf(state.day) === -1) state.day = days[0];
      var entries = p.schedule[state.day];

      scheduleView.innerHTML =
        '<div class="bcp-hero bcp-hero--compact">' +
        auroraWavesSvg() +
        statusBarHtml(clockStr) +
        '  <div class="bcp-topbar">' +
        '    <button type="button" class="bcp-back-btn" data-action="go-home"><span class="material-symbols-outlined">arrow_back</span></button>' +
        '    <div class="bcp-brand-text">' +
        '      <div class="bcp-brand-title">Class Schedule</div>' +
        '      <div class="bcp-brand-sub">' + p.name + " • Section JSON Ready</div>" +
        "    </div>" +
        '    <button type="button" class="bcp-icon-btn" data-action="open-settings"><span class="material-symbols-outlined">settings</span></button>' +
        "  </div>" +
        "</div>" +
        '<div class="bcp-subview-content">' +
        '  <div class="bcp-day-pills">' +
        days
          .map(function (d) {
            return '<button type="button" class="bcp-day-pill' + (state.day === d ? " is-active" : "") + '" data-day="' + d + '">' + d + "</button>";
          })
          .join("") +
        "  </div>" +
        entries
          .map(function (c) {
            var ac = statusColor(c.att, state.threshold);
            return (
              '<div class="bcp-class-card">' +
              '  <div class="bcp-class-top">' +
              '    <span class="bcp-class-name">' + c.name + " (" + c.code + ")</span>" +
              '    <span class="bcp-class-att" style="background:' + statusSoftBg(c.att, state.threshold) + ";color:" + ac + ';">' + c.att + "%</span>" +
              "  </div>" +
              '  <div class="bcp-class-meta">' + c.time + " • Room " + c.room + "</div>" +
              (c.status === "LIVE NOW"
                ? '<div class="bcp-banner-progress" style="margin-top:4px;"><span style="width:' + (c.pct || 55) + '%;"></span></div>'
                : "") +
              "</div>"
            );
          })
          .join("") +
        '  <div class="bcp-card" style="text-align:center;font-size:9px;color:var(--bcp-muted);">Share full week via <strong style="color:var(--bcp-on-bg);">bmsit_cp_schedule_v1</strong> JSON or pin the resizable Schedule Widget.</div>' +
        "</div>";
    }

    function renderIa() {
      var totalExact = 0;
      var totalMax = 0;
      var cards = state.iaSubjects
        .map(function (subj, sIdx) {
          var res = calcBestTwo(subj);
          totalExact += res.exact;
          totalMax += subj.reduced;
          var pct = subj.reduced > 0 ? Math.round((res.exact / subj.reduced) * 100) : 0;
          var barColor = pct >= 80 ? "#16a34a" : pct >= 60 ? "#d97706" : "#dc2626";
          var inputs = subj.marks
            .map(function (val, mIdx) {
              var isBest = res.bestIdx.indexOf(mIdx) !== -1;
              return (
                '<div class="bcp-ia-box' + (isBest ? " is-best" : " is-dropped") + '">' +
                '  <label>IA' + (mIdx + 1) + (isBest ? " ✓" : "") + "</label>" +
                '  <input type="number" min="0" max="' + subj.max + '" value="' + val + '" data-ia-s="' + sIdx + '" data-ia-m="' + mIdx + '" aria-label="' + subj.name + " IA" + (mIdx + 1) + '"/>' +
                "</div>"
              );
            })
            .join("");

          return (
            '<div class="bcp-ia-subj-card">' +
            '  <div class="bcp-class-top">' +
            '    <span class="bcp-class-name">' + subj.name + "</span>" +
            '    <span class="bcp-ia-rounded">Max ' + subj.max + " → " + subj.reduced + "</span>" +
            "  </div>" +
            '  <div class="bcp-ia-inputs">' + inputs + "</div>" +
            '  <div class="bcp-ia-formula">' +
            "    <span>(" + res.bestA + " + " + res.bestB + ") / " + (subj.max * 2) + " × " + subj.reduced + " = <strong>" + res.exact.toFixed(2) + "</strong></span>" +
            '    <span class="bcp-ia-rounded">' + res.rounded + " / " + subj.reduced + "</span>" +
            "  </div>" +
            '  <div class="bcp-banner-progress" style="margin-top:0;"><span style="width:' + Math.min(100, pct) + "%;background:" + barColor + ';"></span></div>' +
            "</div>"
          );
        })
        .join("");

      var overallPct = totalMax > 0 ? Math.round((totalExact / totalMax) * 100) : 0;
      var ringColor = overallPct >= 80 ? "#16a34a" : overallPct >= 60 ? "#d97706" : "#dc2626";

      iaView.innerHTML =
        '<div class="bcp-hero bcp-hero--compact">' +
        auroraWavesSvg() +
        statusBarHtml(clockStr) +
        '  <div class="bcp-topbar">' +
        '    <button type="button" class="bcp-back-btn" data-action="go-home"><span class="material-symbols-outlined">arrow_back</span></button>' +
        '    <div class="bcp-brand-text">' +
        '      <div class="bcp-brand-title">IA Marks Converter</div>' +
        '      <div class="bcp-brand-sub">Best 2 of 3 • Tap marks to test</div>' +
        "    </div>" +
        '    <button type="button" class="bcp-icon-btn" data-action="go-home"><span class="material-symbols-outlined">close</span></button>' +
        "  </div>" +
        "</div>" +
        '<div class="bcp-subview-content">' +
        '  <div class="bcp-ia-summary">' +
        '    <div class="bcp-ring-box" style="width:54px;height:54px;">' +
        ringSvg(21, 4.5, overallPct, ringColor, "var(--bcp-track)", false) +
        '      <div class="bcp-ring-label"><span class="bcp-ring-pct" style="font-size:12px;color:var(--bcp-on-bg);">' + overallPct + "%</span></div>" +
        "    </div>" +
        '    <div>' +
        '      <div style="font-size:9px;color:var(--bcp-muted);font-weight:700;">Total Reduced Marks</div>' +
        '      <div style="font-size:15px;font-weight:800;color:var(--bcp-on-bg);">' + totalExact.toFixed(2) + ' <span style="font-size:11px;color:var(--bcp-muted);">/ ' + totalMax + "</span></div>" +
        '      <div style="font-size:8.5px;color:#16a34a;font-weight:700;">Rounded: ' + Math.round(totalExact) + " / " + totalMax + " • 100% Offline</div>" +
        "    </div>" +
        "  </div>" +
        cards +
        "</div>";
    }

    function renderNotif() {
      var p = PROFILES[state.profileIdx];
      var color = statusColor(p.overall, state.threshold);
      var sorted = p.subjects.slice().sort(function (a, b) {
        return a.pct - b.pct;
      });
      var lowest = sorted[0];

      var cardHtml = state.lockRedacted
        ? '<div class="bcp-notif-card">' +
          '  <div class="bcp-notif-head">' +
          '    <div style="width:36px;height:36px;border-radius:10px;background:rgba(139,92,246,0.22);display:flex;align-items:center;justify-content:center;color:#c4b5fd;"><span class="material-symbols-outlined" style="font-size:18px;">lock</span></div>' +
          '    <div style="flex:1;min-width:0;">' +
          '      <div style="font-size:10.5px;font-weight:800;">BMSIT CP • Locked</div>' +
          '      <div style="font-size:9px;color:#a7b0c2;">Attendance updated — unlock device to view</div>' +
          "    </div>" +
          "  </div>" +
          '  <div style="font-size:8px;color:#7c8599;">VISIBILITY_PRIVATE hides student photo, name, USN &amp; percentages on the lock screen.</div>' +
          "</div>"
        : '<div class="bcp-notif-card">' +
          '  <div class="bcp-notif-head">' +
          '    <div class="bcp-notif-avatar">' +
          ringSvg(20, 3.2, p.overall, color, "rgba(255,255,255,0.18)", false) +
          '      <img src="assets/bms25_emblem.png" alt="Student avatar"/>' +
          '      <span class="bcp-notif-pct-pill" style="background:' + color + ';">' + p.overall + "%</span>" +
          "    </div>" +
          '    <div style="flex:1;min-width:0;">' +
          '      <div style="display:flex;align-items:center;justify-content:space-between;gap:4px;">' +
          '        <span style="font-size:10.5px;font-weight:800;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">' + p.headline + "</span>" +
          '        <span style="font-size:7px;font-weight:800;padding:2px 5px;border-radius:5px;background:' + statusSoftBg(p.overall, state.threshold) + ";color:" + color + ';">' + p.badge + "</span>" +
          "      </div>" +
          '      <div style="font-size:8.5px;color:#a7b0c2;">' + p.name + " • " + p.overall + "% avg • Lowest: " + lowest.short + " (" + lowest.pct + "%)</div>" +
          "    </div>" +
          "  </div>" +
          '  <div class="bcp-notif-tiles">' +
          sorted
            .slice(0, 6)
            .map(function (s) {
              var tc = statusColor(s.pct, state.threshold);
              return (
                '<div class="bcp-notif-tile">' +
                '  <div style="font-size:10px;font-weight:800;color:' + tc + ';">' + s.pct + "%</div>" +
                '  <div style="font-size:7.5px;color:#cbd5e1;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">' + s.short + "</div>" +
                "</div>"
              );
            })
            .join("") +
          "  </div>" +
          '  <div class="bcp-notif-actions">' +
          '    <button type="button" data-action="login">Sync Now</button>' +
          '    <button type="button" data-action="cycle-profile">Switch</button>' +
          '    <button type="button" data-action="go-home">Open App ↗</button>' +
          "  </div>" +
          "</div>";

      notifView.innerHTML =
        '<div class="bcp-notif-shade">' +
        statusBarHtml(clockStr) +
        '  <div class="bcp-topbar">' +
        '    <button type="button" class="bcp-back-btn" data-action="go-home"><span class="material-symbols-outlined">arrow_back</span></button>' +
        '    <div class="bcp-brand-text">' +
        '      <div class="bcp-brand-title">Notification Shade</div>' +
        '      <div class="bcp-brand-sub">v1.2.51 • Photo Ring + Privacy Lock</div>' +
        "    </div>" +
        '    <span class="bcp-micro-badge bcp-micro-badge--accent">LIVE</span>' +
        "  </div>" +
        '  <div class="bcp-notif-toggle-row">' +
        '    <span>Preview state: <strong>' + (state.lockRedacted ? "Lock Screen (Redacted)" : "Unlocked Shade") + "</strong></span>" +
        '    <button type="button" style="border:none;border-radius:6px;padding:3px 7px;background:#6d28d9;color:#fff;font-size:8.5px;font-weight:700;cursor:pointer;" data-action="toggle-lock">' + (state.lockRedacted ? "Unlock" : "Lock Screen") + "</button>" +
        "  </div>" +
        cardHtml +
        '  <div style="font-size:8.5px;color:#94a3b8;line-height:1.45;padding:4px 2px;">' +
        "    Your fetched Contineo student photo renders inside the circular attendance arc with a bottom % pill when unlocked (falls back to the BMSITM 25 crest)." +
        "  </div>" +
        "</div>";
    }

    function renderSettings() {
      var hzOptions = ["Auto", "60", "90", "120", "144"];
      settingsBackdrop.innerHTML =
        '<div class="bcp-sheet">' +
        '  <div style="display:flex;align-items:center;justify-content:space-between;padding-bottom:6px;border-bottom:1px solid var(--bcp-border);">' +
        '    <div style="display:flex;align-items:center;gap:6px;font-size:12px;font-weight:800;">' +
        '      <span class="material-symbols-outlined" style="font-size:16px;color:var(--bcp-accent);">tune</span>' +
        "      <span>BMSIT CP Settings</span>" +
        "    </div>" +
        '    <button type="button" class="bcp-icon-btn" style="background:var(--bcp-card);color:var(--bcp-on-bg);width:24px;height:24px;" data-action="close-settings"><span class="material-symbols-outlined" style="font-size:14px;">close</span></button>' +
        "  </div>" +
        '  <div class="bcp-sheet-item" style="flex-direction:column;align-items:stretch;">' +
        '    <div style="display:flex;justify-content:space-between;"><strong>Display Refresh Rate</strong><span style="color:var(--bcp-accent);font-weight:700;">' + (state.hz === "Auto" ? "Auto Max" : state.hz + " Hz") + "</span></div>" +
        '    <div class="bcp-hz-pills">' +
        hzOptions
          .map(function (hz) {
            return '<button type="button" class="bcp-hz-pill' + (state.hz === hz ? " is-active" : "") + '" data-hz="' + hz + '">' + (hz === "Auto" ? "Auto" : hz) + "</button>";
          })
          .join("") +
        "    </div>" +
        "  </div>" +
        '  <div class="bcp-sheet-item"><div><strong>Theme Mode</strong><div style="font-size:8px;color:var(--bcp-muted);">Tap to switch Dark / AMOLED / Light</div></div><button type="button" style="border:none;border-radius:7px;padding:4px 8px;background:var(--bcp-accent-soft);color:var(--bcp-accent);font-size:8.5px;font-weight:800;cursor:pointer;" data-action="cycle-theme">' + THEMES[state.themeIdx].toUpperCase() + "</button></div>" +
        '  <div class="bcp-sheet-item"><div><strong>Shortage Threshold</strong><div style="font-size:8px;color:var(--bcp-muted);">Highlights rings &amp; alerts</div></div><button type="button" style="border:none;border-radius:7px;padding:4px 8px;background:var(--bcp-warn-soft);color:#d97706;font-size:8.5px;font-weight:800;cursor:pointer;" data-action="toggle-threshold">' + state.threshold + "%</button></div>" +
        '  <div class="bcp-sheet-item"><div><strong>1×1 Live % Icon Widget</strong><div style="font-size:8px;color:var(--bcp-muted);">Auto-syncs outside the app</div></div><span style="color:#16a34a;font-weight:800;font-size:8.5px;">READY</span></div>' +
        '  <div class="bcp-sheet-item"><div><strong>1280px Desktop Mode</strong><div style="font-size:8px;color:var(--bcp-muted);">Full Contineo charts &amp; PDFs</div></div><span style="color:#16a34a;font-weight:800;font-size:8.5px;">ON</span></div>' +
        '  <div class="bcp-sheet-item"><div><strong>AES-256 Hardware Vault</strong><div style="font-size:8px;color:var(--bcp-muted);">Zero cloud credential storage</div></div><span style="color:var(--bcp-accent);font-weight:800;font-size:8.5px;">KEYSTORE</span></div>' +
        '  <button type="button" style="width:100%;border:none;border-radius:11px;padding:9px;background:var(--bcp-accent-strong);color:#fff;font-size:11px;font-weight:800;cursor:pointer;margin-top:2px;" data-action="close-settings">Done</button>' +
        "</div>";
      settingsBackdrop.classList.toggle("is-open", state.settingsOpen);
    }

    function stopCarousel() {
      if (state.carouselTimer) {
        clearTimeout(state.carouselTimer);
        state.carouselTimer = null;
      }
    }

    function restartCarouselProgress() {
      stopCarousel();
      if (state.screen !== "home" || state.settingsOpen) return;
      var fills = homeView.querySelectorAll(".bcp-dot-fill");
      fills.forEach(function (f, i) {
        f.style.transition = "none";
        f.style.width = i === state.slideIdx ? "8%" : "0%";
      });
      var activeFill = fills[state.slideIdx];
      if (activeFill) {
        requestAnimationFrame(function () {
          requestAnimationFrame(function () {
            activeFill.style.transition = "width " + AUTO_SLIDE_MS + "ms linear";
            activeFill.style.width = "100%";
          });
        });
      }
      state.carouselTimer = setTimeout(function () {
        state.slideIdx = (state.slideIdx + 1) % 2;
        var track = homeView.querySelector(".bcp-carousel-track");
        var dots = homeView.querySelectorAll(".bcp-dot");
        if (track) track.style.transform = "translateX(-" + state.slideIdx * 50 + "%)";
        dots.forEach(function (d, i) {
          d.classList.toggle("is-active", i === state.slideIdx);
        });
        restartCarouselProgress();
      }, AUTO_SLIDE_MS);
    }

    function syncActiveTab() {
      var tabs = container.querySelectorAll(".bcp-screen-tab");
      var target = state.settingsOpen ? "settings" : state.screen;
      tabs.forEach(function (t) {
        t.classList.toggle("is-active", t.getAttribute("data-tab") === target);
      });
    }

    function showScreen(name) {
      if (state.loadingTimer) {
        clearTimeout(state.loadingTimer);
        state.loadingTimer = null;
      }
      state.settingsOpen = false;
      settingsBackdrop.classList.remove("is-open");
      state.screen = name;
      screenEl.setAttribute("data-bcp-theme", THEMES[state.themeIdx]);
      container.querySelectorAll(".bcp-view").forEach(function (v) {
        v.classList.toggle("is-active", v.getAttribute("data-view") === name);
      });
      if (name === "home") renderHome();
      else {
        stopCarousel();
        if (name === "schedule") renderSchedule();
        else if (name === "ia") renderIa();
        else if (name === "notif") renderNotif();
      }
      syncActiveTab();
    }

    function runLoginSim() {
      showScreen("loading");
      loadingStepEl.textContent = "Step 1/3 • Filling USN & putdate() DOB…";
      state.loadingTimer = setTimeout(function () {
        loadingStepEl.textContent = "Step 2/3 • Submitting ID card challenge…";
        state.loadingTimer = setTimeout(function () {
          loadingStepEl.textContent = "Step 3/3 • Syncing attendance rings & photo…";
          state.loadingTimer = setTimeout(function () {
            state.lockRedacted = false;
            showScreen("notif");
          }, 550);
        }, 650);
      }, 650);
    }

    container.addEventListener("click", function (e) {
      var tabBtn = e.target.closest("[data-tab]");
      if (tabBtn) {
        var tab = tabBtn.getAttribute("data-tab");
        if (tab === "settings") {
          state.settingsOpen = true;
          stopCarousel();
          renderSettings();
          syncActiveTab();
        } else {
          showScreen(tab);
        }
        return;
      }

      var slideBtn = e.target.closest("[data-slide]");
      if (slideBtn) {
        state.slideIdx = Number(slideBtn.getAttribute("data-slide")) || 0;
        var track = homeView.querySelector(".bcp-carousel-track");
        var dots = homeView.querySelectorAll(".bcp-dot");
        if (track) track.style.transform = "translateX(-" + state.slideIdx * 50 + "%)";
        dots.forEach(function (d, i) {
          d.classList.toggle("is-active", i === state.slideIdx);
        });
        restartCarouselProgress();
        return;
      }

      var dayBtn = e.target.closest("[data-day]");
      if (dayBtn) {
        state.day = dayBtn.getAttribute("data-day");
        renderSchedule();
        return;
      }

      var hzBtn = e.target.closest("[data-hz]");
      if (hzBtn) {
        state.hz = hzBtn.getAttribute("data-hz");
        renderSettings();
        return;
      }

      var actionEl = e.target.closest("[data-action]");
      if (!actionEl) {
        if (e.target === settingsBackdrop) {
          state.settingsOpen = false;
          settingsBackdrop.classList.remove("is-open");
          syncActiveTab();
          restartCarouselProgress();
        }
        return;
      }

      var action = actionEl.getAttribute("data-action");
      if (action === "cycle-profile") {
        state.profileIdx = (state.profileIdx + 1) % PROFILES.length;
        if (state.screen === "home") renderHome();
        else if (state.screen === "schedule") renderSchedule();
        else if (state.screen === "notif") renderNotif();
      } else if (action === "cycle-theme") {
        state.themeIdx = (state.themeIdx + 1) % THEMES.length;
        screenEl.setAttribute("data-bcp-theme", THEMES[state.themeIdx]);
        if (state.screen === "home") renderHome();
        if (state.settingsOpen) renderSettings();
      } else if (action === "open-settings") {
        state.settingsOpen = true;
        stopCarousel();
        renderSettings();
        syncActiveTab();
      } else if (action === "close-settings") {
        state.settingsOpen = false;
        settingsBackdrop.classList.remove("is-open");
        syncActiveTab();
        restartCarouselProgress();
      } else if (action === "toggle-threshold") {
        state.threshold = state.threshold === 85 ? 75 : 85;
        renderSettings();
        if (state.screen === "home") renderHome();
        else if (state.screen === "notif") renderNotif();
      } else if (action === "toggle-lock") {
        state.lockRedacted = !state.lockRedacted;
        renderNotif();
      } else if (action === "open-schedule") {
        showScreen("schedule");
      } else if (action === "open-ia") {
        showScreen("ia");
      } else if (action === "open-notif") {
        showScreen("notif");
      } else if (action === "go-home") {
        showScreen("home");
      } else if (action === "login") {
        runLoginSim();
      }
    });

    container.addEventListener("input", function (e) {
      var input = e.target;
      if (!input.hasAttribute || !input.hasAttribute("data-ia-s")) return;
      var sIdx = Number(input.getAttribute("data-ia-s"));
      var mIdx = Number(input.getAttribute("data-ia-m"));
      var subj = state.iaSubjects[sIdx];
      if (!subj) return;
      var parsed = parseFloat(input.value);
      if (isNaN(parsed)) parsed = 0;
      parsed = Math.max(0, Math.min(subj.max, parsed));
      subj.marks[mIdx] = parsed;
      // Preserve focus & cursor while refreshing summary + highlights
      var activeS = sIdx;
      var activeM = mIdx;
      renderIa();
      var nextInput = iaView.querySelector(
        'input[data-ia-s="' + activeS + '"][data-ia-m="' + activeM + '"]'
      );
      if (nextInput) {
        nextInput.focus();
        var len = nextInput.value.length;
        try {
          nextInput.setSelectionRange(len, len);
        } catch (_) {}
      }
    });

    showScreen(state.screen);
  }

  function initAll() {
    var nodes = document.querySelectorAll("[data-bmsit-app-preview]");
    for (var i = 0; i < nodes.length; i++) {
      if (!nodes[i].getAttribute("data-bcp-mounted")) {
        nodes[i].setAttribute("data-bcp-mounted", "1");
        mountPreview(nodes[i]);
      }
    }
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", initAll, { once: true });
  } else {
    initAll();
  }
})();
