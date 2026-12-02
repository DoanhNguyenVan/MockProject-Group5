import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { initNotificationCenter, formatNotificationTime } from '../../src/main/resources/static/js/modules/notifications.js';

function makeEl(tag, id = '') {
  const listeners = {};
  const attrs = {};
  const classes = new Set();
  const el = {
    tagName: tag.toUpperCase(),
    id,
    textContent: '',
    tabIndex: 0,
    style: {},
    children: [],
    classList: {
      add: (...c) => c.forEach((x) => classes.add(x)),
      remove: (...c) => c.forEach((x) => classes.delete(x)),
      toggle: (c, force) => {
        if (force === undefined) classes.has(c) ? classes.delete(c) : classes.add(c);
        else if (force) classes.add(c);
        else classes.delete(c);
      },
      contains: (c) => classes.has(c),
    },
    setAttribute: (k, v) => { attrs[k] = String(v); },
    getAttribute: (k) => attrs[k] ?? null,
    addEventListener: (evt, fn) => { (listeners[evt] ||= []).push(fn); },
    dispatch: (evt, payload = {}) => (listeners[evt] || []).forEach((fn) => fn(payload)),
    appendChild: (c) => { el.children.push(c); return c; },
    replaceChildren: (...nodes) => { el.children = [...nodes]; },
    contains: (node) => node === el || el.children.includes(node),
  };
  return el;
}

test('formatNotificationTime formats ISO timestamps safely', () => {
  assert.equal(formatNotificationTime('2026-12-01T14:30:12'), '2026-12-01 14:30');
  assert.equal(formatNotificationTime(null), '');
});

test('initNotificationCenter loads unread count, renders list, marks read and marks all read', async () => {
  const ids = {
    navNotificationBtn: makeEl('button', 'navNotificationBtn'),
    navNotificationMenu: makeEl('div', 'navNotificationMenu'),
    navNotificationBadge: makeEl('span', 'navNotificationBadge'),
    navNotificationList: makeEl('div', 'navNotificationList'),
    btnMarkAllNotificationsRead: makeEl('button', 'btnMarkAllNotificationsRead'),
    btnFilterNotifAll: makeEl('button', 'btnFilterNotifAll'),
    btnFilterNotifUnread: makeEl('button', 'btnFilterNotifUnread'),
  };
  ids.navNotificationBadge.classList.add('d-none');

  const doc = {
    getElementById: (id) => ids[id] || null,
    createElement: (tag) => makeEl(tag),
    addEventListener: () => {},
  };

  const calls = [];
  const fetchImpl = async (url, opts = {}) => {
    calls.push({ url, method: opts.method || 'GET' });
    if (url.includes('/unread-count')) {
      return { ok: true, json: async () => ({ unreadCount: 2 }) };
    }
    if (url.includes('/read-all')) {
      return { ok: true, json: async () => ({ markedRead: 2, unreadCount: 0 }) };
    }
    if (url.includes('/read')) {
      return { ok: true, json: async () => ({ id: 10, read: true }) };
    }
    return {
      ok: true,
      json: async () => ({
        content: [
          {
            id: 10,
            title: 'Yêu cầu hoàn tiền #RFD-1 đã bị từ chối',
            message: 'Lý do: Quá hạn',
            targetUrl: '/contact?refundCode=RFD-1',
            read: false,
            createdAt: '2026-12-01T14:00:00',
          },
        ],
      }),
    };
  };

  const ctrl = initNotificationCenter(doc, fetchImpl);
  await ctrl.refreshUnreadCount();
  assert.equal(ids.navNotificationBadge.textContent, '2');
  assert.equal(ids.navNotificationBadge.classList.contains('d-none'), false);

  await ctrl.loadNotifications();
  assert.equal(ids.navNotificationList.children.length, 1);

  await ctrl.markOneRead(10);
  assert.equal(ids.navNotificationBadge.textContent, '1');

  await ctrl.markAllRead();
  assert.equal(ids.navNotificationBadge.classList.contains('d-none'), true);
  assert.ok(calls.some((c) => c.url === '/api/notifications/read-all' && c.method === 'POST'));
});

test('navbar.html, contact-refund.js, admin/refunds.html and refund-ops.js wire notification bell and appeal UI safely', () => {
  const navbar = fs.readFileSync('src/main/resources/templates/fragments/navbar.html', 'utf8');
  assert.ok(navbar.includes('id="navNotificationBtn"'));
  assert.ok(navbar.includes('id="navNotificationBadge"'));
  assert.ok(navbar.includes('id="navNotificationMenu"'));
  assert.ok(navbar.includes('notifications.js'));

  const notifJs = fs.readFileSync('src/main/resources/static/js/modules/notifications.js', 'utf8');
  assert.equal(/innerHTML\s*=/.test(notifJs), false, 'notifications.js must never use innerHTML');

  const contactJs = fs.readFileSync('src/main/resources/static/js/modules/contact-refund.js', 'utf8');
  assert.ok(contactJs.includes('customerAppealEvidenceFile'));
  assert.ok(contactJs.includes('/api/refunds/evidence/upload'));
  assert.ok(contactJs.includes('appealDeadlineAt'));

  const adminHtml = fs.readFileSync('src/main/resources/templates/admin/refunds.html', 'utf8');
  assert.ok(adminHtml.includes('id="opsAppealSearchInput"'));

  const opsJs = fs.readFileSync('src/main/resources/static/js/modules/refund-ops.js', 'utf8');
  assert.ok(opsJs.includes('originalRejectionReason'));
  assert.ok(opsJs.includes('internalNote'));
});
