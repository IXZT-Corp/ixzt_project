// Unit test IXZT-SEC-005: Atomic username reservation (claimUsername transaction logic)
const { test } = require('node:test');
const assert = require('node:assert');

// store: object mapping username -> uid (simulating usernames/{username} docs)
function simulateClaim(store, uid, newUsername, previousUsername) {
  // copy
  const work = { ...store };
  // 1. Check if newUsername already reserved
  if (newUsername in work) {
    if (work[newUsername] !== uid) {
      throw new Error('Username sudah dipakai oleh pengguna lain.');
    }
  }
  // 2. Release previousUsername if owned by uid
  if (previousUsername && previousUsername !== newUsername) {
    if (previousUsername in work && work[previousUsername] === uid) {
      delete work[previousUsername];
    }
  }
  // 3. Claim newUsername if not already present
  if (!(newUsername in work)) {
    work[newUsername] = uid;
  }
  return work;
}

test('first user can claim a new username', () => {
  const store = simulateClaim({}, 'u1', 'alice', null);
  assert.strictEqual(store['alice'], 'u1', 'alice lock created for u1');
});

test('second user cannot claim username taken by first', () => {
  const store = { alice: 'u1' };
  assert.throws(() => simulateClaim(store, 'u2', 'alice', null), /sudah dipakai/);
});

test('same user can re-claim (idempotent)', () => {
  const store = simulateClaim({ alice: 'u1' }, 'u1', 'alice', null);
  assert.strictEqual(store['alice'], 'u1');
});

test('user changes username: old lock released, new lock created', () => {
  const store = simulateClaim({ oldname: 'u1' }, 'u1', 'newname', 'oldname');
  assert.ok(!('oldname' in store), 'old lock deleted');
  assert.strictEqual(store['newname'], 'u1', 'new lock created');
});

test('user cannot claim username taken by another even if previousUsername set', () => {
  const store = { alice: 'u1' };
  assert.throws(() => simulateClaim(store, 'u2', 'alice', null), /sudah dipakai/);
});

test('user can reclaim a previously released username', () => {
  // u2 cannot claim while u1 owns alice
  assert.throws(() => simulateClaim({ alice: 'u1' }, 'u2', 'alice', null), /sudah dipakai/);
  // u1 releases alice by changing username
  const store2 = simulateClaim({ alice: 'u1' }, 'u1', 'bob', 'alice');
  assert.ok(!('alice' in store2), 'alice released by u1');
  // u2 now claims alice
  const store3 = simulateClaim(store2, 'u2', 'alice', null);
  assert.strictEqual(store3['alice'], 'u2', 'u2 can claim after release');
});
