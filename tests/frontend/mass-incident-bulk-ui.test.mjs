import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';

test('Static safety & structural verification for Screening Cancellation & Bulk Processing UI', () => {
  const jsSource = fs.readFileSync('src/main/resources/static/js/modules/mass-incident-bulk.js', 'utf8');
  assert.equal(/\binnerHTML\b|\bouterHTML\b|\binsertAdjacentHTML\b/.test(jsSource), false,
    'mass-incident-bulk.js must never contain HTML injection sinks');

  const dashHtml = fs.readFileSync('src/main/resources/templates/manager/dashboard.html', 'utf8');
  assert.ok(dashHtml.includes('/manager/incidents/screening-cancellation'));
  assert.ok(dashHtml.includes('/manager/refunds/bulk'));

  const scHtml = fs.readFileSync('src/main/resources/templates/manager/screening-cancellation.html', 'utf8');
  assert.ok(scHtml.includes('id="scIncidentType"'));
  assert.ok(scHtml.includes('id="scShowtimesBody"'));
  assert.ok(scHtml.includes('id="scImpactPreviewCard"'));
  assert.ok(scHtml.includes('id="scDashboardTabs"'));
  assert.ok(scHtml.includes('#scTabOverview'));
  assert.ok(scHtml.includes('#scTabBookings'));
  assert.ok(scHtml.includes('#scTabTickets'));
  assert.ok(scHtml.includes('#scTabFnb'));
  assert.ok(scHtml.includes('#scTabEmails'));
  assert.ok(scHtml.includes('#scTabPayouts'));
  assert.ok(scHtml.includes('#scTabAudit'));
  assert.ok(scHtml.includes('id="btnScRetryFailedEmails"'));

  const bulkHtml = fs.readFileSync('src/main/resources/templates/manager/bulk-refunds.html', 'utf8');
  assert.ok(bulkHtml.includes('id="bulkFilterIncidentId"'));
  assert.ok(bulkHtml.includes('id="bulkFilterCinemaId"'));
  assert.ok(bulkHtml.includes('id="bulkFilterMovieId"'));
  assert.ok(bulkHtml.includes('id="bulkFilterShowtimeId"'));
  assert.ok(bulkHtml.includes('id="bulkFilterRefundStatus"'));
  assert.ok(bulkHtml.includes('id="bulkFilterPayoutStatus"'));
  assert.ok(bulkHtml.includes('id="bulkFilterCategory"'));
  assert.ok(bulkHtml.includes('id="bulkFilterEmailStatus"'));
  assert.ok(bulkHtml.includes('id="btnBulkValidate"'));
  assert.ok(bulkHtml.includes('id="btnBulkApprove"'));
  assert.ok(bulkHtml.includes('id="btnBulkRetryEmails"'));
  assert.ok(bulkHtml.includes('id="btnBulkPreviewPayout"'));
  assert.ok(bulkHtml.includes('id="btnBulkExportCsv"'));
  assert.ok(bulkHtml.includes('id="bulkPayoutPreviewModal"'));

  const custDetailHtml = fs.readFileSync('src/main/resources/templates/customer/refund-detail.html', 'utf8');
  assert.ok(custDetailHtml.includes('id="custBankConfirmForm"'));
  assert.ok(custDetailHtml.includes('id="btnCustBankSave"'));

  const custRefundJs = fs.readFileSync('src/main/resources/static/js/modules/customer-refunds.js', 'utf8');
  assert.equal(/\.(?:innerHTML|outerHTML)\s*=|insertAdjacentHTML\s*\(/.test(custRefundJs), false,
    'customer-refunds.js must never contain HTML injection sinks');
  assert.ok(custRefundJs.includes('/bank-account'));

  const adminRefundsHtml = fs.readFileSync('src/main/resources/templates/admin/refunds.html', 'utf8');
  assert.ok(adminRefundsHtml.includes('/manager/incidents/screening-cancellation'));
  assert.ok(adminRefundsHtml.includes('/manager/refunds/bulk'));
});
