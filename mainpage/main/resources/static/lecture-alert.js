/* Lecture reminder pop-up was made with the help of AI (Claude). */
(() => {
  const LEAD_MINUTES = 10;
  const SHOWN_KEY = 'lectureAlertsShown';

  const banner = document.createElement('section');
  banner.className = 'lecture-alert';
  banner.setAttribute('role', 'alert');
  banner.innerHTML = `
    <span class="lecture-alert-icon" aria-hidden="true">
      <svg viewBox="0 0 24 24"><path d="M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9m-8 13h4"/></svg>
    </span>
    <div class="lecture-alert-copy">
      <p class="lecture-alert-label">STARTING SOON</p>
      <strong data-alert-title></strong>
      <span data-alert-details></span>
    </div>
    <a class="lecture-alert-action" href="/check-in" data-alert-checkin>Check in</a>
    <button class="lecture-alert-close" type="button" aria-label="Dismiss reminder">×</button>
  `;
  document.body.append(banner);

  let hideTimer;

  function todayKey() {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
  }

  function alreadyShown() {
    try { return JSON.parse(localStorage.getItem(SHOWN_KEY) || '[]'); } catch (_error) { return []; }
  }

  function markShown(key) {
    const shown = alreadyShown().filter((item) => item.startsWith(todayKey()));
    shown.push(key);
    try { localStorage.setItem(SHOWN_KEY, JSON.stringify(shown)); } catch (_error) { /* storage unavailable */ }
  }

  function hide() {
    banner.classList.remove('show');
    window.clearTimeout(hideTimer);
  }

  function show(session, minutesLeft) {
    const when = minutesLeft <= 1 ? 'in 1 minute' : `in ${minutesLeft} minutes`;
    banner.querySelector('[data-alert-title]').textContent = `${session.title} starts ${when}`;
    banner.querySelector('[data-alert-details]').textContent = [
      `${(session.startTime || '').slice(0, 5)}–${(session.endTime || '').slice(0, 5)}`,
      session.location || (session.deliveryMode === 'ONLINE' ? 'Online' : ''),
      session.moduleCode
    ].filter(Boolean).join(' · ');
    banner.querySelector('[data-alert-checkin]').hidden = session.deliveryMode !== 'IN_PERSON';
    banner.classList.add('show');
    window.clearTimeout(hideTimer);
    hideTimer = window.setTimeout(hide, 30_000);
  }

  async function loadTodaySessions() {
    try {
      const response = await fetch(`/api/dashboard?date=${todayKey()}&view=day`, { headers: { Accept: 'application/json' } });
      if (!response.ok) return null;
      return (await response.json()).sessions || [];
    } catch (_error) {
      return null;
    }
  }

  async function preview() {
    const sessions = await loadTodaySessions();
    if (!sessions || !sessions.length) return;
    const now = new Date();
    const next = sessions.find((session) => new Date(`${session.date}T${session.startTime}`) > now) || sessions[0];
    show(next, LEAD_MINUTES);
  }

  async function check() {
    const sessions = await loadTodaySessions();
    if (!sessions) return;

    const now = new Date();
    const shown = alreadyShown();
    const upcoming = sessions
      .map((session) => ({ session, start: new Date(`${session.date}T${session.startTime}`) }))
      .filter(({ start }) => start > now && start - now <= LEAD_MINUTES * 60_000)
      .sort((a, b) => a.start - b.start);

    if (new URLSearchParams(location.search).has('preview-alert')) {
      preview();
      return;
    }

    for (const { session, start } of upcoming) {
      const key = `${session.date}|${session.id}`;
      if (shown.includes(key)) continue;
      markShown(key);
      show(session, Math.ceil((start - now) / 60_000));
      break;
    }
  }

  banner.querySelector('.lecture-alert-close').addEventListener('click', hide);
  document.querySelectorAll('[data-test-alert]').forEach((button) => button.addEventListener('click', preview));
  document.addEventListener('keydown', (event) => { if (event.key === 'Escape') hide(); });

  check();
  window.setInterval(() => { if (document.visibilityState === 'visible') check(); }, 30_000);
  document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'visible') check(); });
})();
