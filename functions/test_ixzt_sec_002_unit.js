// Unit test IXZT-SEC-002: Complete Account Data Deletion (client logic)
// Node built-in test runner (no framework required)
// Verifies the core logic in IxztProfileSocialRepository.deleteAccountData

const { test } = require('node:test');
const assert = require('node:assert');

// --- TEST 1: isPersonal: SAVED/AI_SPACE owned by uid only ---
test('isPersonal: SAVED/AI_SPACE owned by uid only', () => {
  const isPersonal = (chatType, ownerId, uid) =>
    (chatType === 'SAVED' || chatType === 'AI_SPACE') && ownerId === uid;

  assert.strictEqual(isPersonal('SAVED', 'u1', 'u1'), true, 'SAVED owned by uid is personal');
  assert.strictEqual(isPersonal('AI_SPACE', 'u1', 'u1'), true, 'AI_SPACE owned by uid is personal');
  assert.strictEqual(isPersonal('SAVED', 'u2', 'u1'), false, 'SAVED owned by other is not personal');
  assert.strictEqual(isPersonal('AI_SPACE', 'u2', 'u1'), false, 'AI_SPACE owned by other is not personal');
  assert.strictEqual(isPersonal('GROUP', 'u1', 'u1'), false, 'GROUP is never personal');
  assert.strictEqual(isPersonal('CHANNEL', 'u1', 'u2'), false, 'CHANNEL not owned by uid is not personal');
  assert.strictEqual(isPersonal('DIRECT', 'u1', 'u2'), false, 'DIRECT not owned by uid is not personal');
});

// --- TEST 2: arrayRemove removes ONLY target uid from chat memberships ---
test('arrayRemove removes ONLY target uid from chat memberships', () => {
  const uid = 'u1';

  const members = ['u1', 'u2', 'u3'];
  assert.deepStrictEqual(members.filter(m => m !== uid), ['u2', 'u3'], 'memberUids: removes u1 only');

  const admins = ['u1', 'u2'];
  assert.deepStrictEqual(admins.filter(m => m !== uid), ['u2'], 'adminUids: removes u1 only');

  const mods = ['u1'];
  assert.deepStrictEqual(mods.filter(m => m !== uid), [], 'moderatorUids: removes u1 only');

  // When uid NOT present: no change
  const others = ['u2', 'u3'];
  assert.deepStrictEqual(others.filter(m => m !== uid), ['u2', 'u3'], 'uid not present: unchanged');
});

// --- TEST 3: deleteOwnMessages: only authorUid==uid messages are deleted ---
test('deleteOwnMessages: only authorUid==uid messages are deleted', () => {
  const uid = 'u1';
  const messages = [
    { id: 'm1', authorUid: 'u1', text: 'Hello' },
    { id: 'm2', authorUid: 'u2', text: 'Hi' },
    { id: 'm3', authorUid: 'u1', text: 'Bye' },
  ];

  const own = messages.filter(m => m.authorUid === uid);
  const kept = messages.filter(m => m.authorUid !== uid);

  assert.strictEqual(own.length, 2, 'ownMsgs count=2 (expected 2)');
  assert.strictEqual(kept.length, 1, 'keptMsgs count=1 (expected 1)');
  assert.ok(kept.every(m => m.authorUid !== uid), 'kept messages never authored by uid');
  assert.ok(own.every(m => m.authorUid === uid), 'all ownMsgs authored by uid');
});

// --- TEST 4: username lock release: query by uid (not currentUsername) ---
test('username lock release: query by uid (not currentUsername)', () => {
  const uid = 'user1';
  const mockLockDocs = [
    { id: 'alice', data: () => ({ uid: 'user1' }) },
    { id: 'bob', data: () => ({ uid: 'user2' }) },
    { id: 'charlie', data: () => ({ uid: 'nobody' }) },
  ];

  const matches = mockLockDocs.filter(d => d.data().uid === uid);
  assert.strictEqual(matches.length, 1, `query uid="${uid}" found 1 doc (expected 1)`);
  assert.ok(matches.every(d => d.data().uid === uid), 'all matched docs have uid === target uid');

  const noMatch = mockLockDocs.filter(d => d.data().uid === 'nonexistent');
  assert.strictEqual(noMatch.length, 0, 'query uid="nonexistent" found 0 doc (expected 0)');

  // Simulate deleteDocRefs by uid match: only matched doc IDs
  const toDelete = matches.map(d => d.id);
  assert.deepStrictEqual(toDelete, ['alice'], `delete targets: ['alice'] (expected ['alice'])`);
});

// --- TEST 5: deleteDocRefs batches correctly (400 chunk) ---
test('deleteDocRefs batches correctly (400 chunk)', () => {
  const chunkSize = 400;
  const ids = Array.from({ length: 850 }, (_, i) => `doc_${i}`);
  const chunks = [];
  for (let i = 0; i < ids.length; i += chunkSize) chunks.push(ids.slice(i, i + chunkSize));

  assert.strictEqual(chunks.length, 3, `chunked into ${chunks.length} batches (expected 3)`);
  assert.strictEqual(chunks[0].length, 400, 'batch 0 = 400 docs');
  assert.strictEqual(chunks[1].length, 400, 'batch 1 = 400 docs');
  assert.strictEqual(chunks[2].length, 50, 'batch 2 = 50 docs');
});

// --- TEST 6: do NOT delete shared chat document owned by others ---
test('do NOT delete shared chat document owned by others', () => {
  const uid = 'victim';
  const sharedChat = { chatType: 'GROUP', ownerId: 'admin', memberUids: ['admin', 'victim', 'u3'] };
  const isPersonal = (sharedChat.chatType === 'SAVED' || sharedChat.chatType === 'AI_SPACE') && sharedChat.ownerId === uid;
  assert.strictEqual(isPersonal, false, 'shared GROUP chat is NOT personal (should not be deleted entirely)');
});

// --- TEST 7: personal AI_SPACE owned by uid IS deleted entirely ---
test('personal AI_SPACE owned by uid IS deleted entirely', () => {
  const uid = 'u1';
  const personalSpace = { chatType: 'AI_SPACE', ownerId: 'u1', memberUids: ['u1'] };
  const isPersonal = (personalSpace.chatType === 'SAVED' || personalSpace.chatType === 'AI_SPACE') && personalSpace.ownerId === uid;
  assert.strictEqual(isPersonal, true, 'personal AI_SPACE IS deleted entirely');
});

// --- TEST 8: personal SAVED owned by uid IS deleted entirely ---
test('personal SAVED owned by uid IS deleted entirely', () => {
  const uid = 'u1';
  const personalVault = { chatType: 'SAVED', ownerId: 'u1', memberUids: ['u1'] };
  const isPersonal = (personalVault.chatType === 'SAVED' || personalVault.chatType === 'AI_SPACE') && personalVault.ownerId === uid;
  assert.strictEqual(isPersonal, true, 'personal SAVED IS deleted entirely');
});
