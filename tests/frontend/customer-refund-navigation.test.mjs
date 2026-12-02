import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import {
  formatVnd,
  formatDt,
  describeCustomerRefundStatus,
  describeAppealStatus,
} from '../../src/main/resources/static/js/modules/customer-refunds.js';

test('customer refund and appeal status labels are clean English without raw codes', () => {
  assert.equal(describeCustomerRefundStatus('REJECTED', 'REJECTED').label, 'Rejected');
  assert.equal(describeCustomerRefundStatus('UNDER_REVIEW', 'MORE_INFO_REQUIRED').label, 'More Info Required');
  assert.equal(describeCustomerRefundStatus('SUCCESS', 'COMPLETED').label, 'Refund Completed');
  assert.equal(describeAppealStatus('APPEAL_SUBMITTED').label, 'Appeal Submitted');
  assert.equal(describeAppealStatus('APPEAL_UNDER_REVIEW').label, 'Appeal Under Review');
  assert.equal(describeAppealStatus('APPEAL_ACCEPTED').label, 'Appeal Accepted');
  assert.equal(describeAppealStatus('APPEAL_REJECTED').label, 'Appeal Rejected');
  assert.equal(formatDt('2026-12-01T16:00:00'), '2026-12-01 16:00');
  assert.ok(formatVnd(39000).includes('VND'));
});

test('Customer, Manager, and Admin templates include breadcrumbs, responsive layout, and zero unsafe innerHTML/secrets', () => {
  const listHtml = fs.readFileSync('src/main/resources/templates/customer/refunds.html', 'utf8');
  assert.ok(listHtml.includes('aria-label="breadcrumb"'));
  assert.ok(listHtml.includes('id="tabBtnMyRefunds"'));
  assert.ok(listHtml.includes('id="tabBtnMyAppeals"'));
  assert.ok(listHtml.includes('id="tabBtnMyNotifications"'));

  const detailHtml = fs.readFileSync('src/main/resources/templates/customer/refund-detail.html', 'utf8');
  assert.ok(detailHtml.includes('col-12 col-lg-8'));
  assert.ok(detailHtml.includes('col-12 col-lg-4'));
  assert.ok(detailHtml.includes('id="custPrimaryActionSlot"'));

  const appealHtml = fs.readFileSync('src/main/resources/templates/customer/refund-appeal.html', 'utf8');
  assert.ok(appealHtml.includes('id="dedicatedAppealForm"'));
  assert.ok(appealHtml.includes('id="dedicatedAppealFile"'));

  const navbar = fs.readFileSync('src/main/resources/templates/fragments/navbar.html', 'utf8');
  assert.ok(navbar.includes('href="/my-refunds"'));

  const mgrHtml = fs.readFileSync('src/main/resources/templates/manager/dashboard.html', 'utf8');
  assert.ok(mgrHtml.includes('aria-label="breadcrumb"'));
  assert.ok(mgrHtml.includes('href="/manager/appeals"'));

  const adminHtml = fs.readFileSync('src/main/resources/templates/admin/refunds.html', 'utf8');
  assert.ok(adminHtml.includes('aria-label="breadcrumb"'));
  assert.ok(adminHtml.includes('href="/admin/appeals"'));
  assert.ok(adminHtml.includes('href="/admin/activity-logs"'));

  const custJs = fs.readFileSync('src/main/resources/static/js/modules/customer-refunds.js', 'utf8');
  assert.equal(/innerHTML\s*=/.test(custJs), false, 'customer-refunds.js must never use innerHTML');
  assert.equal(/api[-_ ]?key|checksum/i.test(custJs), false, 'no credentials in frontend JS');
});
