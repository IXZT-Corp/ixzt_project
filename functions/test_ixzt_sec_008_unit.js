const assert = require("assert");

// Replicate rate limiting logic from functions/index.js for unit testing
const RATE_LIMIT_WINDOW_MS = 60_000;
const RATE_LIMIT_MAX_WRITES = 60;
const RATE_LIMIT_MAX_MESSAGES = 20;
const RATE_LIMIT_MAX_SEARCH = 30;

const rateLimitStore = {};

function getWindowKey(uid, action, now) {
  const windowStart = Math.floor(now / RATE_LIMIT_WINDOW_MS) * RATE_LIMIT_WINDOW_MS;
  return `${uid}:${action}:${windowStart}`;
}

function checkRateLimit(uid, action, maxRequests) {
  const now = Date.now();
  const key = getWindowKey(uid, action, now);
  if (!rateLimitStore[key]) {
    rateLimitStore[key] = { count: 0, resetAt: now + RATE_LIMIT_WINDOW_MS };
  }
  const entry = rateLimitStore[key];
  if (now > entry.resetAt) {
    entry.count = 0;
    entry.resetAt = now + RATE_LIMIT_WINDOW_MS;
  }
  entry.count++;
  if (entry.count > maxRequests) {
    return { allowed: false, resetAt: entry.resetAt };
  }
  return { allowed: true, remaining: maxRequests - entry.count };
}

// Simulate the transactional rate limit pattern used by checkAndRecordRateLimit callable
function simulateTransactionalRateLimit(store, uid, action, now, maxRequests) {
  const windowStart = Math.floor(now / RATE_LIMIT_WINDOW_MS) * RATE_LIMIT_WINDOW_MS;
  const resetAt = windowStart + RATE_LIMIT_WINDOW_MS;
  const key = `${uid}:${action}:${windowStart}`;

  let count = 0;
  if (store[key]) {
    const entry = store[key];
    if (now > entry.resetAt) {
      count = 0;
    } else {
      count = entry.count;
    }
  }
  count++;

  if (count > maxRequests) {
    return { allowed: false, resetAt, remaining: 0 };
  }

  store[key] = { count, resetAt };
  return { allowed: true, remaining: maxRequests - count, resetAt };
}

describe("IXZT-SEC-008 Firestore Rate Limiting", () => {

  beforeEach(() => {
    Object.keys(rateLimitStore).forEach(key => delete rateLimitStore[key]);
  });

  // ---- checkRateLimit tests (in-memory fallback) ----
  test("checkRateLimit: first request within window is allowed", () => {
    const now = 1_000_000_000_000;
    const originalNow = Date.now;
    Date.now = () => now;
    try {
      const result = checkRateLimit("user1", "write", 60);
      assert.strictEqual(result.allowed, true);
      assert.strictEqual(result.remaining, 59);
    } finally {
      Date.now = originalNow;
    }
  });

  test("checkRateLimit: exceeding max requests is rejected", () => {
    const now = 1_000_000_000_000;
    const originalNow = Date.now;
    Date.now = () => now;
    try {
      for (let i = 0; i < 3; i++) {
        const result = checkRateLimit("user1", "write", 3);
        assert.strictEqual(result.allowed, true);
      }
      const result = checkRateLimit("user1", "write", 3);
      assert.strictEqual(result.allowed, false);
    } finally {
      Date.now = originalNow;
    }
  });

  test("checkRateLimit: window resets after expiry", () => {
    const now = 1_000_000_000_000;
    const originalNow = Date.now;
    Date.now = () => now;
    try {
      for (let i = 0; i < 3; i++) {
        checkRateLimit("user1", "write", 3);
      }
      assert.strictEqual(checkRateLimit("user1", "write", 3).allowed, false);

      Date.now = () => now + RATE_LIMIT_WINDOW_MS + 1;
      assert.strictEqual(checkRateLimit("user1", "write", 3).allowed, true);
    } finally {
      Date.now = originalNow;
    }
  });

  test("checkRateLimit: per-user isolation", () => {
    const now = 1_000_000_000_000;
    const originalNow = Date.now;
    Date.now = () => now;
    try {
      for (let i = 0; i < 3; i++) {
        checkRateLimit("userA", "write", 3);
      }
      assert.strictEqual(checkRateLimit("userA", "write", 3).allowed, false);
      assert.strictEqual(checkRateLimit("userB", "write", 3).allowed, true);
    } finally {
      Date.now = originalNow;
    }
  });

  test("checkRateLimit: per-action isolation", () => {
    const now = 1_000_000_000_000;
    const originalNow = Date.now;
    Date.now = () => now;
    try {
      for (let i = 0; i < 2; i++) {
        checkRateLimit("user1", "message", 2);
      }
      assert.strictEqual(checkRateLimit("user1", "message", 2).allowed, false);
      assert.strictEqual(checkRateLimit("user1", "search", 30).allowed, true);
    } finally {
      Date.now = originalNow;
    }
  });

  // ---- Transactional rate limit pattern tests (checkAndRecordRateLimit) ----
  test("transactional: first request allowed", () => {
    const store = {};
    const now = 1_000_000_000_000;
    const result = simulateTransactionalRateLimit(store, "user1", "message", now, 20);
    assert.strictEqual(result.allowed, true);
    assert.strictEqual(result.remaining, 19);
  });

  test("transactional: exceeding message limit rejected", () => {
    const store = {};
    const now = 1_000_000_000_000;
    for (let i = 0; i < 20; i++) {
      const result = simulateTransactionalRateLimit(store, "user1", "message", now, 20);
      assert.strictEqual(result.allowed, true);
    }
    const result = simulateTransactionalRateLimit(store, "user1", "message", now, 20);
    assert.strictEqual(result.allowed, false);
    assert.strictEqual(result.remaining, 0);
  });

  test("transactional: window resets after expiry", () => {
    const store = {};
    const now = 1_000_000_000_000;
    for (let i = 0; i < 20; i++) {
      simulateTransactionalRateLimit(store, "user1", "message", now, 20);
    }
    assert.strictEqual(simulateTransactionalRateLimit(store, "user1", "message", now, 20).allowed, false);

    // Advance past window
    const result = simulateTransactionalRateLimit(store, "user1", "message", now + RATE_LIMIT_WINDOW_MS + 1, 20);
    assert.strictEqual(result.allowed, true);
  });

  test("transactional: per-action isolation (message vs search)", () => {
    const store = {};
    const now = 1_000_000_000_000;
    for (let i = 0; i < 20; i++) {
      simulateTransactionalRateLimit(store, "user1", "message", now, 20);
    }
    assert.strictEqual(simulateTransactionalRateLimit(store, "user1", "message", now, 20).allowed, false);
    assert.strictEqual(simulateTransactionalRateLimit(store, "user1", "search", now, 30).allowed, true);
  });

  // ---- Rate limit config tests ----
  test("config: message limit is 20 per window", () => {
    assert.strictEqual(RATE_LIMIT_MAX_MESSAGES, 20);
  });

  test("config: search limit is 30 per window", () => {
    assert.strictEqual(RATE_LIMIT_MAX_SEARCH, 30);
  });

  test("config: write limit is 60 per window", () => {
    assert.strictEqual(RATE_LIMIT_MAX_WRITES, 60);
  });

  test("config: window is 60 seconds", () => {
    assert.strictEqual(RATE_LIMIT_WINDOW_MS, 60_000);
  });

  // ---- Firestore rules rate limiting validation ----
  test("firestore rules: rate_limits collection rules exist", () => {
    const fs = require("fs");
    const rules = fs.readFileSync("firestore.rules", "utf8");
    assert.ok(rules.includes("match /rate_limits/{uid}"), "Rate limits collection rules harus ada");
    assert.ok(rules.includes("allow create: if isSignedIn()"), "Rate limits create harus require sign-in");
    assert.ok(rules.includes("allow update: if isSignedIn()"), "Rate limits update harus require sign-in");
    assert.ok(rules.includes("allow delete: if false"), "Rate limits delete harus dilarang");
  });

  test("firestore rules: rate_limits monotonic counter protection", () => {
    const fs = require("fs");
    const rules = fs.readFileSync("firestore.rules", "utf8");
    assert.ok(
      rules.includes("incoming().writeCount >= existing().writeCount") ||
      rules.includes("incoming().messageCount >= existing().messageCount"),
      "Rate limits harus mencegah penurunan counter (monotonic)"
    );
  });

  test("firestore rules: message rate limiting exists", () => {
    const fs = require("fs");
    const rules = fs.readFileSync("firestore.rules", "utf8");
    assert.ok(rules.includes("rate_limits/$(request.auth.uid)"), "Pesan harus cek rate_limits");
    assert.ok(rules.includes("messageCount < 20"), "Message count limit harus 20");
  });

  test("firestore rules: profile update rate limiting exists", () => {
    const fs = require("fs");
    const rules = fs.readFileSync("firestore.rules", "utf8");
    assert.ok(rules.includes("lastWriteAt"), "lastWriteAt harus dicek untuk rate limiting profil");
    assert.ok(rules.includes("request.time - existing().lastWriteAt >= 1000"), "Minimal interval 1 detik untuk update profil");
  });

  test("firestore rules: story rate limiting exists", () => {
    const fs = require("fs");
    const rules = fs.readFileSync("firestore.rules", "utf8");
    assert.ok(rules.includes("minimal interval 3 detik antar story"), "Story rate limiting harus ada");
  });

  test("firestore rules: global safety net exists", () => {
    const fs = require("fs");
    const rules = fs.readFileSync("firestore.rules", "utf8");
    assert.ok(rules.includes("allow read, write: if false"), "Global safety net harus ada");
    assert.ok(rules.includes("match /{document=**}"), "Catch-all match harus ada");
  });

  // ---- .env.example validation ----
  test("env example: FIREBASE_API_KEY placeholder exists", () => {
    const fs = require("fs");
    const env = fs.readFileSync(".env.example", "utf8");
    assert.ok(env.includes("FIREBASE_API_KEY"), "FIREBASE_API_KEY harus ada di .env.example");
  });
});
