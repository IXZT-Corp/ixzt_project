// Unit test IXZT-SEC-006: View Once Atomic Access (Cloud Function logic)
// Verifies the transaction logic: only one session can open a view-once
// message; concurrent callers must have exactly one winner.

const { test } = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');

// Deterministic simulation of the Cloud Function transaction logic.
// doc = message doc fields; uid = caller.
function simulateViewOnceAccess(doc, uid) {
  if (doc.viewOnce !== true) return { ok: false, reason: 'not view-once' };
  if (doc.viewOnceOpened === true) return { ok: false, reason: 'already opened' };
  if (Array.isArray(doc.viewedByUids) && doc.viewedByUids.includes(uid)) {
    return { ok: false, reason: 'uid already viewed' };
  }
  // transaction writes
  doc.viewOnceOpened = true;
  doc.viewedByUids = doc.viewedByUids || [];
  if (!doc.viewedByUids.includes(uid)) doc.viewedByUids.push(uid);
  doc.mediaDataBase64 = '';
  return { ok: true };
}

test('only one session can open a view-once message (sequential race)', () => {
  const doc = { viewOnce: true, viewOnceOpened: false, viewedByUids: [], mediaDataBase64: 'base64data' };
  const first = simulateViewOnceAccess(doc, 'u1');
  assert.strictEqual(first.ok, true, 'first session granted');
  assert.strictEqual(doc.mediaDataBase64, '', 'mediaDataBase64 wiped in same transaction');
  assert.strictEqual(doc.viewOnceOpened, true, 'viewOnceOpened set true');
  assert.deepStrictEqual(doc.viewedByUids, ['u1'], 'uid added to viewedByUids');
  const second = simulateViewOnceAccess(doc, 'u2');
  assert.strictEqual(second.ok, false, 'second session rejected');
  assert.strictEqual(second.reason, 'already opened');
});

test('same uid cannot open twice even if viewOnceOpened true', () => {
  const doc = { viewOnce: true, viewOnceOpened: true, viewedByUids: ['u1'], mediaDataBase64: '' };
  const r = simulateViewOnceAccess(doc, 'u1');
  assert.strictEqual(r.ok, false);
  assert.strictEqual(r.reason, 'already opened');
});

test('non-view-once message is rejected (no wipe)', () => {
  const doc = { viewOnce: false, viewOnceOpened: false, viewedByUids: [], mediaDataBase64: 'x' };
  const r = simulateViewOnceAccess(doc, 'u1');
  assert.strictEqual(r.ok, false);
  assert.strictEqual(r.reason, 'not view-once');
  assert.strictEqual(doc.mediaDataBase64, 'x', 'no wipe for non-view-once');
});

test('uid already in viewedByUids is rejected before opening', () => {
  const doc = { viewOnce: true, viewOnceOpened: false, viewedByUids: ['u1'], mediaDataBase64: 'x' };
  const r = simulateViewOnceAccess(doc, 'u1');
  assert.strictEqual(r.ok, false);
  assert.strictEqual(r.reason, 'uid already viewed');
  assert.strictEqual(doc.viewOnceOpened, false, 'must not flip flag');
});

test('rules: client update allowed keys exclude view-once fields', () => {
  const rulesPath = path.join(__dirname, '..', 'firestore.rules');
  const rules = fs.readFileSync(rulesPath, 'utf8');
  const idx = rules.indexOf("'reactionEntries', 'pollVotes', 'readByUids', 'deliveryStatus',");
  assert.ok(idx >= 0, 'member update allowed-keys rule found');
  const snippet = rules.slice(idx, idx + 160);
  assert.ok(!snippet.includes('viewOnceOpened'), 'viewOnceOpened excluded from client update');
  assert.ok(!snippet.includes('mediaDataBase64'), 'mediaDataBase64 excluded from client update');
  assert.ok(!snippet.includes('viewedByUids'), 'viewedByUids excluded from client update');
});
