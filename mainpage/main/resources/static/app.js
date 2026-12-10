if (document.querySelector('#home')) {
const overlay = document.querySelector('#overlay');
const drawerClose = document.querySelector('.drawer-close');
const toast = document.querySelector('#toast');
let selectedDate = new Date();
let selectedView = 'day';
let selectedDeliveryMode = 'ALL';
let previouslyFocused = null;
let toastTimer;

function localDateKey(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function formatDate(date, options) {
  return new Intl.DateTimeFormat('en-GB', options).format(date);
}

function setPageDates() {
  const today = new Date();
  document.querySelector('[data-current-date]').textContent = formatDate(today, {
    weekday: 'short', day: 'numeric', month: 'short'
  });
  document.querySelector('[data-current-date-long]').textContent = formatDate(today, {
    weekday: 'long', day: 'numeric', month: 'long', year: 'numeric'
  });
  document.querySelector('[data-date-select]').value = localDateKey(selectedDate);
}

function showToast(message) {
  toast.textContent = message;
  toast.classList.add('show');
  window.clearTimeout(toastTimer);
  toastTimer = window.setTimeout(() => toast.classList.remove('show'), 2800);
}

function makeText(tag, className, value) {
  const element = document.createElement(tag);
  if (className) element.className = className;
  element.textContent = value ?? '';
  return element;
}

const iconPaths = {
    home: 'M3 10.5 12 3l9 7.5M5.5 9v11h13V9M9.5 20v-6h5v6',
    calendar: 'M7 3v4m10-4v4M4 9h16M5 5h14a1 1 0 0 1 1 1v13H4V6a1 1 0 0 1 1-1Zm3 8h3m-3 4h3m3-4h2',
    scan: 'M4 8V5a1 1 0 0 1 1-1h3m8 0h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3m-8 0H5a1 1 0 0 1-1-1v-3M8 8h3v3H8zm5 5h3v3h-3zm0-5h3m-8 8h3',
    bell: 'M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9m-8 13h4',
    mail: 'M3 5h18v14H3zM3 6l9 7 9-7',
    book: 'M4 5.5A2.5 2.5 0 0 1 6.5 3H20v16H6.5A2.5 2.5 0 0 0 4 21zM4 5.5v15.5m4-14h8m-8 4h8',
    map: 'M12 21s7-6.1 7-12a7 7 0 1 0-14 0c0 5.9 7 12 7 12Zm0-9a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z',
    sport: 'M4 8h3l2 3h6l2-3h3v8h-3l-2-3H9l-2 3H4zM12 11v2',
    events: 'm12 3 1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9L12 3Zm6 11 .9 2.1L21 17l-2.1.9L18 20l-.9-2.1L15 17l2.1-.9L18 14Z'
};

function createFeatureIcon(name) {
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  svg.setAttribute('viewBox', '0 0 24 24');
  svg.setAttribute('aria-hidden', 'true');
  svg.setAttribute('focusable', 'false');
  const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
  path.setAttribute('d', iconPaths[name]);
  svg.append(path);
  return svg;
}

function renderFeatureIcons() {

  function iconName(element) {
    if (element.dataset.icon) return element.dataset.icon;
    const container = element.closest('a, button');
    const href = container?.getAttribute('href') || '';
    if (element.classList.contains('campus-mark')) return 'map';
    if (element.classList.contains('hero-symbol')) return 'calendar';
    if (container?.classList.contains('notification-trigger')) return 'bell';
    if (href === '#home') return 'home';
    if (href === '#schedule') return 'calendar';
    if (href.includes('check-in')) return 'scan';
    if (href.includes('outlook')) return 'mail';
    if (href.includes('minerva')) return 'book';
    if (href.includes('library')) return 'book';
    if (href.includes('campusmap')) return 'map';
    if (href.includes('sport')) return 'sport';
    if (href.includes('events')) return 'events';
    return null;
  }

  const targets = '.nav-icon, .feature-icon, .service-icon, .mobile-nav a > span:first-child, .mobile-nav button > span:first-child, .campus-mark, .hero-symbol, .overview-icon[data-icon]';
  document.querySelectorAll(targets).forEach((element) => {
    const name = iconName(element);
    if (!name) return;
    element.replaceChildren(createFeatureIcon(name));
  });
}

function sessionLocation(session) {
  const text = session.location || (session.deliveryMode === 'ONLINE' ? 'Online' : 'Location to be confirmed');
  if (!session.mapUrl) return makeText('span', '', text);
  const link = document.createElement('a');
  link.href = session.mapUrl;
  link.target = '_blank';
  link.rel = 'noopener noreferrer';
  link.textContent = text;
  return link;
}

function createSessionRow(session, isNext, view) {
  const row = document.createElement('article');
  row.className = `session-row${isNext ? ' is-next' : ''}`;
  const time = document.createElement('time');
  time.dateTime = `${session.date}T${session.startTime}`;
  time.append(document.createTextNode((session.startTime || '').slice(0, 5)));
  time.append(makeText('small', '', (session.endTime || '').slice(0, 5)));

  const marker = makeText('span', 'timeline-mark', '');
  marker.setAttribute('aria-hidden', 'true');
  const card = document.createElement('div');
  card.className = 'session-card';
  const typeText = session.attendanceType === 'DROP_IN' ? 'DROP-IN' : 'TEACHING';
  const kind = makeText('span', 'session-kind', typeText);
  if (isNext) kind.append(makeText('span', 'session-badge', 'NEXT'));
  if (view !== 'day') kind.append(makeText('span', 'session-badge', formatDate(new Date(`${session.date}T12:00:00`), { weekday: 'short', day: 'numeric', month: 'short' })));
  const title = makeText('h3', '', session.title || session.moduleName || 'Teaching session');
  const details = document.createElement('div');
  details.className = 'session-meta';
  details.append(sessionLocation(session));
  if (session.moduleCode) details.append(makeText('span', '', session.moduleCode));
  if (session.moduleLecturer) details.append(makeText('span', '', `With ${session.moduleLecturer}`));
  if (session.deliveryMode === 'ONLINE') details.append(makeText('span', '', 'Online'));
  if (session.accessNotes) card.append(kind, title, details, makeText('small', 'session-access', session.accessNotes));
  else card.append(kind, title, details);
  row.append(time, marker, card);
  return row;
}

function renderSessions(payload) {
  const list = document.querySelector('[data-session-list]');
  list.replaceChildren();
  const sessions = payload.sessions || [];
  const query = document.querySelector('[data-session-search]').value.trim().toLocaleLowerCase();
  const visibleSessions = sessions.filter((session) => {
    const matchesQuery = !query || [session.title, session.moduleName, session.moduleCode, session.location, session.moduleLecturer]
      .some((value) => (value || '').toLocaleLowerCase().includes(query));
    const matchesMode = selectedDeliveryMode === 'ALL' || session.deliveryMode === selectedDeliveryMode;
    return matchesQuery && matchesMode;
  });
  const now = new Date();
  const next = sessions.find((session) => new Date(`${session.date}T${session.startTime}`) >= now)
    || (payload.sampleData ? sessions[0] : null);

  if (!sessions.length) {
    list.append(makeText('p', 'empty-state', 'Nothing scheduled for this date. Enjoy the breathing space.'));
  } else if (!visibleSessions.length) {
    list.append(makeText('p', 'empty-state', 'No sessions match these filters. Choose another type or clear your search.'));
  } else {
    let previousDate = '';
    visibleSessions.forEach((session) => {
      if (payload.view !== 'day' && session.date !== previousDate) {
        list.append(makeText('p', 'timeline-date', formatDate(new Date(`${session.date}T12:00:00`), {
          weekday: 'long', day: 'numeric', month: 'short'
        })));
        previousDate = session.date;
      }
      list.append(createSessionRow(session, session.id === next?.id, payload.view));
    });
  }

  const headingDate = new Date(`${payload.date}T12:00:00`);
  const isToday = payload.date === localDateKey(new Date());
  const heading = document.querySelector('#timetable-heading');
  heading.textContent = payload.view === 'week'
    ? `Week of ${formatDate(headingDate, { day: 'numeric', month: 'short' })}`
    : payload.view === 'month'
      ? formatDate(headingDate, { month: 'long', year: 'numeric' })
      : isToday ? "Today's timetable" : `${formatDate(headingDate, { weekday: 'long' })}'s timetable`;

  document.querySelector('[data-session-source]').textContent = payload.sampleData ? 'Example schedule' : 'From your timetable';
  document.querySelector('[data-session-summary]').textContent = sessions.length
    ? `${visibleSessions.length}${query || selectedDeliveryMode !== 'ALL' ? ` of ${sessions.length}` : ''} session${visibleSessions.length === 1 ? '' : 's'} in this view`
    : 'See your teaching sessions';
  document.querySelector('[data-schedule-note]').textContent = payload.sampleData
    ? 'This example helps show how timetable data will appear.'
    : 'Your saved timetable, including room and access details.';

  document.querySelectorAll('[data-delivery-filter]').forEach((button) => {
    const active = button.dataset.deliveryFilter === selectedDeliveryMode;
    button.classList.toggle('active', active);
    button.setAttribute('aria-pressed', String(active));
  });

  const title = document.querySelector('#next-session-heading');
  const nextTime = document.querySelector('[data-next-time]');
  const nextLocation = document.querySelector('[data-next-location]');
  const lecturer = document.querySelector('[data-next-lecturer]');
  const checkIn = document.querySelector('[data-check-in-link]');
  const checkInNote = document.querySelector('[data-checkin-note]');
  if (!next) {
    title.textContent = payload.view === 'day' ? 'No more sessions today' : 'Nothing else coming up';
    nextTime.textContent = 'Take a moment between classes';
    nextLocation.textContent = '';
    lecturer.textContent = '';
    checkIn.hidden = true;
    checkInNote.textContent = 'Your next session will appear here.';
  } else {
    title.textContent = next.title || next.moduleName || 'Your next session';
    nextTime.textContent = `${formatDate(new Date(`${next.date}T12:00:00`), { weekday: 'short', day: 'numeric', month: 'short' })} · ${(next.startTime || '').slice(0, 5)}–${(next.endTime || '').slice(0, 5)}`;
    nextLocation.textContent = next.location || (next.deliveryMode === 'ONLINE' ? 'Online session' : 'Location to be confirmed');
    lecturer.textContent = next.moduleLecturer ? `With ${next.moduleLecturer}` : (next.moduleCode || '');
    const canCheckIn = next.attendanceType === 'MANDATORY' && next.deliveryMode === 'IN_PERSON';
    checkIn.hidden = !canCheckIn;
    checkInNote.textContent = canCheckIn
      ? 'The scanner is a prototype; attendance is not saved yet.'
      : 'Check-in appears here for eligible in-person sessions.';
  }
  document.querySelector('[data-sample-tag]').textContent = payload.sampleData ? 'EXAMPLE' : 'LIVE';
}

function notificationIcon(type) {
  if (type === 'ROOM_CHANGE') return ['room', '↗'];
  if (type === 'ASSIGNMENT_DEADLINE') return ['assignment', '!'];
  return ['', '◷'];
}

function createNotification(item, inDrawer = false) {
  const article = document.createElement('article');
  article.className = inDrawer ? 'drawer-notice' : 'notification-item';
  const [iconStyle, iconText] = notificationIcon(item.type);
  const noticeIcon = makeText('span', `notice-icon ${iconStyle}`, '');
  const iconName = item.type === 'ROOM_CHANGE' ? 'map' : item.type === 'ASSIGNMENT_DEADLINE' ? 'book' : 'bell';
  noticeIcon.append(createFeatureIcon(iconName));
  article.append(noticeIcon);
  const copy = document.createElement('div');
  const title = document.createElement('p');
  title.append(makeText('strong', '', item.title));
  title.append(document.createTextNode(` ${item.message}`));
  const created = new Date(item.createdAt);
  const timeLabel = Number.isNaN(created.getTime()) ? '' : formatDate(created, { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });
  copy.append(title, makeText('small', '', timeLabel));
  article.append(copy);
  if (!item.isRead && !inDrawer) article.append(makeText('span', 'unread-dot', ''));
  if (inDrawer && !item.isRead) {
    const readButton = makeText('button', 'mark-read', 'Mark as read');
    readButton.type = 'button';
    readButton.dataset.notificationId = item.id;
    article.append(readButton);
  }
  return article;
}

function renderNotifications(payload) {
  const preview = document.querySelector('[data-notification-preview]');
  const drawer = document.querySelector('[data-notification-drawer-list]');
  const notifications = payload.notifications || [];
  const unread = payload.unreadNotificationCount || 0;
  preview.replaceChildren();
  drawer.replaceChildren();

  if (!notifications.length) {
    preview.append(makeText('p', 'empty-state', 'No new updates. You’re all caught up.'));
    drawer.append(makeText('p', 'empty-state', 'You’re all caught up.'));
  } else {
    notifications.slice(0, 3).forEach((item) => preview.append(createNotification(item)));
    notifications.forEach((item) => drawer.append(createNotification(item, true)));
  }
  document.querySelectorAll('[data-notification-count]').forEach((element) => {
    element.textContent = String(unread);
    element.hidden = unread === 0;
  });
  document.querySelector('[data-notification-dot]').hidden = unread === 0;
  document.querySelector('[data-drawer-notification-count]').textContent = unread ? `${unread} unread` : 'All caught up';
  drawer.querySelectorAll('[data-notification-id]').forEach((button) => {
    button.addEventListener('click', async () => {
      try {
        const response = await fetch(`/api/notifications/${encodeURIComponent(button.dataset.notificationId)}/read`, { method: 'POST' });
        if (!response.ok) throw new Error('Read status could not be updated');
        await loadDashboard();
      } catch (_error) {
        showToast('Could not update that notification. Please try again.');
      }
    });
  });
}

function renderDashboard(payload) {
  window.currentDashboardPayload = payload;
  const sessions = payload.sessions || [];
  const date = new Date(`${payload.date}T12:00:00`);
  const period = payload.view === 'month'
    ? formatDate(date, { month: 'long', year: 'numeric' })
    : payload.view === 'week'
      ? `Week of ${formatDate(date, { day: 'numeric', month: 'short' })}`
      : formatDate(date, { weekday: 'long', day: 'numeric', month: 'short' });
  document.querySelector('[data-overview-period]').textContent = period;
  document.querySelector('#overview-heading').textContent = payload.view === 'day'
    ? 'Your day at a glance'
    : payload.view === 'week' ? 'Your week at a glance' : 'Your month at a glance';
  document.querySelector('[data-stat-total]').textContent = String(sessions.length);
  document.querySelector('[data-stat-campus]').textContent = String(sessions.filter((session) => session.deliveryMode === 'IN_PERSON').length);
  document.querySelector('[data-stat-online]').textContent = String(sessions.filter((session) => session.deliveryMode === 'ONLINE').length);
  document.querySelector('[data-data-source-note]').textContent = payload.sampleData
    ? 'Timetable and reminders below are example feature data.'
    : 'Timetable and reminders are connected to the app modules.';
  renderSessions(payload);
  renderNotifications(payload);
}

async function loadDashboard() {
  const params = new URLSearchParams({ date: localDateKey(selectedDate), view: selectedView });
  const refreshButton = document.querySelector('[data-refresh]');
  const source = document.querySelector('[data-session-source]');
  refreshButton.disabled = true;
  refreshButton.textContent = 'Loading…';
  source.textContent = 'Updating…';
  try {
    const response = await fetch(`/api/dashboard?${params}`, { headers: { Accept: 'application/json' } });
    if (!response.ok) throw new Error('Dashboard data is unavailable');
    renderDashboard(await response.json());
    document.querySelector('[data-api-status]').textContent = 'Ktor API connected';
    document.querySelector('.runtime-status').classList.add('connected');
  } catch (_error) {
    document.querySelector('[data-api-status]').textContent = 'Ktor API offline';
    document.querySelector('.runtime-status').classList.remove('connected');
    document.querySelector('[data-data-source-note]').textContent = 'Static preview: run the Ktor app to connect timetable and notification data.';
    document.querySelector('[data-session-source]').textContent = 'Static preview';
    document.querySelector('[data-schedule-note]').textContent = 'The live schedule appears when the Ktor app and timetable database are available.';
    document.querySelector('#next-session-heading').textContent = 'Your next session';
    document.querySelector('[data-next-time]').textContent = 'Timetable preview';
    document.querySelector('[data-next-location]').textContent = '';
    document.querySelector('[data-next-lecturer]').textContent = '';
    document.querySelector('[data-check-in-link]').hidden = true;
    document.querySelector('[data-checkin-note]').textContent = 'Run the Ktor app to connect timetable and check-in features.';
    source.textContent = 'Offline';
  } finally {
    refreshButton.disabled = false;
    refreshButton.textContent = 'Refresh';
  }
}

function shiftMonth(date, amount) {
  const shifted = new Date(date);
  const originalDay = shifted.getDate();
  shifted.setDate(1);
  shifted.setMonth(shifted.getMonth() + amount);
  const finalDay = new Date(shifted.getFullYear(), shifted.getMonth() + 1, 0).getDate();
  shifted.setDate(Math.min(originalDay, finalDay));
  return shifted;
}

function setSelectedDate(date) {
  selectedDate = date;
  document.querySelector('[data-date-select]').value = localDateKey(date);
  loadDashboard();
}

function openNotifications(event) {
  event?.preventDefault();
  previouslyFocused = document.activeElement;
  overlay.classList.add('open');
  overlay.setAttribute('aria-hidden', 'false');
  document.body.style.overflow = 'hidden';
  drawerClose.focus();
}

function closeNotifications() {
  overlay.classList.remove('open');
  overlay.setAttribute('aria-hidden', 'true');
  document.body.style.overflow = '';
  previouslyFocused?.focus?.();
}

renderFeatureIcons();
setPageDates();
loadDashboard();

document.querySelectorAll('.notification-trigger').forEach((button) => button.addEventListener('click', openNotifications));
drawerClose.addEventListener('click', closeNotifications);
overlay.addEventListener('click', (event) => { if (event.target === overlay) closeNotifications(); });
document.addEventListener('keydown', (event) => {
  if (event.key === 'Escape' && overlay.classList.contains('open')) closeNotifications();
});
document.querySelectorAll('[data-timetable-view]').forEach((button) => {
  button.addEventListener('click', () => {
    document.querySelectorAll('[data-timetable-view]').forEach((item) => {
      item.classList.toggle('active', item === button);
      item.setAttribute('aria-pressed', String(item === button));
    });
    selectedView = button.dataset.timetableView;
    loadDashboard();
  });
});
document.querySelector('[data-date-select]').addEventListener('change', (event) => {
  if (event.target.value) setSelectedDate(new Date(`${event.target.value}T12:00:00`));
});
document.querySelectorAll('[data-date-step]').forEach((button) => {
  button.addEventListener('click', () => {
    const nextDate = new Date(selectedDate);
    if (selectedView === 'week') nextDate.setDate(nextDate.getDate() + (Number(button.dataset.dateStep) * 7));
    else if (selectedView === 'month') {
      setSelectedDate(shiftMonth(nextDate, Number(button.dataset.dateStep)));
      return;
    }
    else nextDate.setDate(nextDate.getDate() + Number(button.dataset.dateStep));
    setSelectedDate(nextDate);
  });
});
document.querySelector('[data-today]').addEventListener('click', () => setSelectedDate(new Date()));
document.querySelector('[data-refresh]').addEventListener('click', loadDashboard);
document.querySelector('[data-session-search]').addEventListener('input', () => {
  if (window.currentDashboardPayload) renderSessions(window.currentDashboardPayload);
});
document.querySelectorAll('[data-delivery-filter]').forEach((button) => {
  button.addEventListener('click', () => {
    const requestedMode = button.dataset.deliveryFilter;
    selectedDeliveryMode = requestedMode === selectedDeliveryMode && requestedMode !== 'ALL' ? 'ALL' : requestedMode;
    if (window.currentDashboardPayload) renderSessions(window.currentDashboardPayload);
  });
});
document.querySelectorAll('.side-nav a[href^="#"], .mobile-nav a[href^="#"]').forEach((link) => {
  link.addEventListener('click', () => {
    document.querySelectorAll('.side-nav .nav-link[href^="#"]').forEach((item) => {
      const active = item.hash === link.hash;
      item.classList.toggle('active', active);
      if (active) item.setAttribute('aria-current', 'page');
      else item.removeAttribute('aria-current');
    });
  });
});
window.setInterval(() => {
  if (document.visibilityState === 'visible') loadDashboard();
}, 60_000);
}
