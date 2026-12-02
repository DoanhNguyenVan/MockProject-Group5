import { getCsrfHeaders } from '../core/http-client.js';

/**
 * Persistent Notification Center for authenticated users (Customer, Manager, Admin).
 * Renders all server content safely with textContent (never innerHTML).
 */
export function formatNotificationTime(iso) {
  if (!iso) return '';
  return String(iso).replace('T', ' ').slice(0, 16);
}

export function initNotificationCenter(
  doc = (typeof document !== 'undefined' ? document : null),
  fetchImpl = (typeof fetch !== 'undefined' ? fetch : null)
) {
  if (!doc || !fetchImpl) return null;
  const get = (id) => doc.getElementById(id);
  const bellBtn = get('navNotificationBtn');
  const menu = get('navNotificationMenu');
  const badge = get('navNotificationBadge');
  const listEl = get('navNotificationList');
  if (!bellBtn || !menu || !listEl) return null;

  const state = {
    open: false,
    unreadOnly: false,
    unreadCount: 0,
    items: [],
    loading: false,
  };

  function renderBadge(count) {
    state.unreadCount = Math.max(0, Number(count) || 0);
    if (!badge) return;
    if (state.unreadCount > 0) {
      badge.textContent = state.unreadCount > 99 ? '99+' : String(state.unreadCount);
      badge.classList.remove('d-none');
    } else {
      badge.textContent = '0';
      badge.classList.add('d-none');
    }
  }

  async function refreshUnreadCount() {
    try {
      const res = await fetchImpl('/api/notifications/unread-count', { credentials: 'same-origin' });
      if (!res.ok) return;
      const data = await res.json();
      renderBadge(data.unreadCount);
    } catch (_) {}
  }

  function renderList() {
    listEl.replaceChildren();
    if (!state.items.length) {
      const empty = doc.createElement('div');
      empty.className = 'text-secondary small text-center py-3 px-2';
      empty.textContent = state.unreadOnly ? 'No unread notifications.' : 'You have no notifications yet.';
      listEl.appendChild(empty);
      return;
    }

    for (const n of state.items) {
      const item = doc.createElement('div');
      item.className = `nav-notif-item ${n.read ? 'is-read' : 'is-unread'}`;
      item.setAttribute('role', 'button');
      item.tabIndex = 0;

      const header = doc.createElement('div');
      header.className = 'd-flex justify-content-between align-items-start gap-2';

      const title = doc.createElement('div');
      title.className = n.read ? 'small fw-semibold text-light' : 'small fw-bold text-white';
      title.textContent = n.title || 'Notification';

      const time = doc.createElement('span');
      time.className = 'small text-secondary flex-shrink-0';
      time.style.fontSize = '0.72rem';
      time.textContent = formatNotificationTime(n.createdAt);

      header.appendChild(title);
      header.appendChild(time);

      const msg = doc.createElement('div');
      msg.className = 'small text-secondary mt-1';
      msg.style.whiteSpace = 'pre-line';
      msg.textContent = n.message || '';

      const footer = doc.createElement('div');
      footer.className = 'd-flex justify-content-between align-items-center mt-2 gap-2';

      const status = doc.createElement('span');
      status.className = n.read ? 'badge bg-secondary' : 'badge bg-danger';
      status.style.fontSize = '0.68rem';
      status.textContent = n.read ? 'Read' : 'New';
      footer.appendChild(status);

      if (!n.read) {
        const readBtn = doc.createElement('button');
        readBtn.type = 'button';
        readBtn.className = 'btn btn-link btn-sm p-0 text-info text-decoration-none';
        readBtn.style.fontSize = '0.75rem';
        readBtn.textContent = 'Mark as read';
        readBtn.addEventListener('click', async (ev) => {
          ev.stopPropagation();
          await markOneRead(n.id);
        });
        footer.appendChild(readBtn);
      }

      item.appendChild(header);
      item.appendChild(msg);
      item.appendChild(footer);

      const handleOpen = async () => {
        if (!n.read) {
          await markOneRead(n.id);
        }
        if (n.targetUrl && typeof window !== 'undefined' && window.location) {
          window.location.href = n.targetUrl;
        }
      };
      item.addEventListener('click', handleOpen);
      item.addEventListener('keydown', (ev) => {
        if (ev.key === 'Enter' || ev.key === ' ') {
          ev.preventDefault();
          handleOpen();
        }
      });

      listEl.appendChild(item);
    }
  }

  async function loadNotifications() {
    if (state.loading) return;
    state.loading = true;
    try {
      const qs = state.unreadOnly ? '?unreadOnly=true&page=0&size=20' : '?page=0&size=20';
      const res = await fetchImpl(`/api/notifications${qs}`, { credentials: 'same-origin' });
      if (!res.ok) return;
      const data = await res.json();
      state.items = Array.isArray(data) ? data : (data.content || []);
      renderList();
    } catch (_) {
    } finally {
      state.loading = false;
    }
  }

  async function markOneRead(id) {
    try {
      const res = await fetchImpl(`/api/notifications/${id}/read`, {
        method: 'PATCH',
        headers: { ...getCsrfHeaders() },
        credentials: 'same-origin',
      });
      if (res.ok) {
        state.items = state.items.map((item) => (item.id === id ? { ...item, read: true } : item));
        renderBadge(Math.max(0, state.unreadCount - 1));
        renderList();
      }
    } catch (_) {}
  }

  async function markAllRead() {
    try {
      const res = await fetchImpl('/api/notifications/read-all', {
        method: 'POST',
        headers: { ...getCsrfHeaders() },
        credentials: 'same-origin',
      });
      if (res.ok) {
        state.items = state.items.map((item) => ({ ...item, read: true }));
        renderBadge(0);
        renderList();
      }
    } catch (_) {}
  }

  function setOpen(nextOpen) {
    state.open = !!nextOpen;
    menu.classList.toggle('show', state.open);
    bellBtn.setAttribute('aria-expanded', state.open ? 'true' : 'false');
    if (state.open) {
      loadNotifications();
    }
  }

  bellBtn.addEventListener('click', (ev) => {
    ev.preventDefault();
    ev.stopPropagation();
    setOpen(!state.open);
  });

  get('btnMarkAllNotificationsRead')?.addEventListener('click', (ev) => {
    ev.stopPropagation();
    markAllRead();
  });

  get('btnFilterNotifAll')?.addEventListener('click', (ev) => {
    ev.stopPropagation();
    state.unreadOnly = false;
    loadNotifications();
  });

  get('btnFilterNotifUnread')?.addEventListener('click', (ev) => {
    ev.stopPropagation();
    state.unreadOnly = true;
    loadNotifications();
  });

  doc.addEventListener('click', (ev) => {
    if (state.open && !bellBtn.contains(ev.target) && !menu.contains(ev.target)) {
      setOpen(false);
    }
  });

  doc.addEventListener('keydown', (ev) => {
    if (ev.key === 'Escape' && state.open) {
      setOpen(false);
    }
  });

  refreshUnreadCount();
  let pollTimer = null;
  if (typeof setInterval === 'function') {
    pollTimer = setInterval(refreshUnreadCount, 30000);
    if (pollTimer && typeof pollTimer.unref === 'function') {
      pollTimer.unref();
    }
  }

  function dispose() {
    if (pollTimer && typeof clearInterval === 'function') {
      clearInterval(pollTimer);
      pollTimer = null;
    }
  }

  return { state, refreshUnreadCount, loadNotifications, markOneRead, markAllRead, setOpen, dispose };
}

if (typeof document !== 'undefined') {
  document.addEventListener('DOMContentLoaded', () => initNotificationCenter(document));
}
