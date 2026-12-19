const assert = require("assert");

describe("IXZT-SEC-010 Firebase API Key Restrictions", () => {

  // ---- Validasi format API Key Firebase ----
  // Firebase API key format: AIza + 35 alphanumeric + underscore/hyphen chars (total ~39 chars)
  const isValidFirebaseApiKeyFormat = (key) => {
    if (typeof key !== "string") return false;
    if (!key.startsWith("AIza")) return false;
    if (key.length < 30 || key.length > 50) return false;
    return /^AIza[A-Za-z0-9_-]+$/.test(key);
  };

  // ---- Validasi package name Android ----
  const isValidAndroidPackageName = (pkg) => {
    if (typeof pkg !== "string") return false;
    return /^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$/.test(pkg);
  };

  // ---- Validasi SHA-1 fingerprint ----
  const isValidSha1Fingerprint = (hash) => {
    if (typeof hash !== "string") return false;
    return /^[0-9a-fA-F]{40}$/.test(hash);
  };

  // ---- Validasi SHA-256 fingerprint ----
  const isValidSha256Fingerprint = (hash) => {
    if (typeof hash !== "string") return false;
    return /^[0-9a-fA-F]{64}$/.test(hash);
  };

  // ---- Validasi daftar API yang diizinkan ----
  const ALLOWED_APIS = [
    "Firebase Authentication API",
    "Cloud Firestore API",
    "Firebase Cloud Storage API",
    "Firebase Cloud Messaging API",
  ];

  const isAllowedApi = (api) => ALLOWED_APIS.includes(api);

  // ---- Test: API Key Format ----
  test("API key: valid format accepted", () => {
    // Gunakan placeholder, bukan key asli (key asli tidak boleh ada di kode)
    assert.strictEqual(isValidFirebaseApiKeyFormat("AIzaSyPlaceholder1234567890abcdef"), true);
  });

  test("API key: invalid format rejected", () => {
    assert.strictEqual(isValidFirebaseApiKeyFormat(""), false);
    assert.strictEqual(isValidFirebaseApiKeyFormat("invalid-key"), false);
    assert.strictEqual(isValidFirebaseApiKeyFormat("AIza"), false);
    assert.strictEqual(isValidFirebaseApiKeyFormat(null), false);
    assert.strictEqual(isValidFirebaseApiKeyFormat(123), false);
    assert.strictEqual(isValidFirebaseApiKeyFormat("AIza" + "x".repeat(200)), false); // terlalu panjang
  });

  test("API key: placeholder detected", () => {
    assert.strictEqual(isValidFirebaseApiKeyFormat("your-firebase-api-key-here"), false);
    assert.strictEqual(isValidFirebaseApiKeyFormat("your-api-key-here"), false);
  });

  // ---- Test: Package Name ----
  test("package name: valid accepted", () => {
    assert.strictEqual(isValidAndroidPackageName("com.aistudio.ixzt.kmxvpq"), true);
  });

  test("package name: invalid rejected", () => {
    assert.strictEqual(isValidAndroidPackageName(""), false);
    assert.strictEqual(isValidAndroidPackageName("com"), false); // tidak cukup level
    assert.strictEqual(isValidAndroidPackageName("Com.Aistudio"), false); // huruf besar
    assert.strictEqual(isValidAndroidPackageName(null), false);
  });

  // ---- Test: SHA-1 Fingerprint ----
  test("SHA-1: valid fingerprint accepted", () => {
    assert.strictEqual(isValidSha1Fingerprint("ead3b3286e7eb632c5ef0583b3cc882e8bc5823b"), true);
  });

  test("SHA-1: invalid rejected", () => {
    assert.strictEqual(isValidSha1Fingerprint(""), false);
    assert.strictEqual(isValidSha1Fingerprint("ead3b3286e7eb632c5ef0583b3cc882e8bc5823"), false); // 39 chars
    assert.strictEqual(isValidSha1Fingerprint("ead3b3286e7eb632c5ef0583b3cc882e8bc5823bz"), false); // karakter non-hex
    assert.strictEqual(isValidSha1Fingerprint(null), false);
  });

  // ---- Test: SHA-256 Fingerprint ----
  test("SHA-256: valid fingerprint accepted", () => {
    const sha256 = "a".repeat(64);
    assert.strictEqual(isValidSha256Fingerprint(sha256), true);
  });

  test("SHA-256: invalid rejected", () => {
    assert.strictEqual(isValidSha256Fingerprint(""), false);
    assert.strictEqual(isValidSha256Fingerprint("a".repeat(63)), false); // 63 chars
    assert.strictEqual(isValidSha256Fingerprint(null), false);
  });

  // ---- Test: Allowed APIs ----
  test("allowed APIs: Firebase Auth accepted", () => {
    assert.strictEqual(isAllowedApi("Firebase Authentication API"), true);
  });

  test("allowed APIs: Cloud Firestore accepted", () => {
    assert.strictEqual(isAllowedApi("Cloud Firestore API"), true);
  });

  test("allowed APIs: non-allowed rejected", () => {
    assert.strictEqual(isAllowedApi("Google Maps API"), false);
    assert.strictEqual(isAllowedApi("YouTube API"), false);
    assert.strictEqual(isAllowedApi("Google Drive API"), false);
    assert.strictEqual(isAllowedApi(null), false);
  });

  // ---- Test: Firestore Rules Security Audit ----
  test("firestore rules: global safety net exists", () => {
    const fs = require("fs");
    const rules = fs.readFileSync("firestore.rules", "utf8");
    assert.ok(rules.includes("allow read, write: if false"), "Global safety net harus ada");
    assert.ok(rules.includes("match /{document=**}"), "Catch-all match harus ada");
  });

  test("firestore rules: username update prohibited", () => {
    const fs = require("fs");
    const rules = fs.readFileSync("firestore.rules", "utf8");
    const usernameSection = rules.substring(
      rules.indexOf("match /usernames/{username}"),
      rules.indexOf("}", rules.indexOf("match /usernames/{username}") + 1) + 1
    );
    assert.ok(usernameSection.includes("allow update: if false"), "Username update harus dilarang");
  });

  test("firestore rules: immutable audit logs", () => {
    const fs = require("fs");
    const rules = fs.readFileSync("firestore.rules", "utf8");
    assert.ok(rules.includes("allow update, delete: if false"), "Audit logs harus immutable");
  });

  // ---- Test: .env.example has placeholder ----
  test("env example: FIREBASE_API_KEY placeholder exists", () => {
    const fs = require("fs");
    const env = fs.readFileSync(".env.example", "utf8");
    assert.ok(env.includes("FIREBASE_API_KEY"), "FIREBASE_API_KEY harus ada di .env.example");
    assert.ok(env.includes("your-firebase-api-key-here"), "Placeholder harus ada");
  });

  // ---- Test: google-services.json has API key (security concern) ----
  test("google-services.json: API key present (needs restriction)", () => {
    const fs = require("fs");
    const gs = JSON.parse(fs.readFileSync("app/google-services.json", "utf8"));
    const apiKey = gs.client[0].api_key[0].current_key;
    assert.ok(apiKey.startsWith("AIza"), "API key harus ada di google-services.json");
    // KEY POINT: Key ini perlu dibatasi di Google Cloud Console
  });

  // ---- Test: Package name in google-services.json ----
  test("google-services.json: package name valid", () => {
    const fs = require("fs");
    const gs = JSON.parse(fs.readFileSync("app/google-services.json", "utf8"));
    const pkg = gs.client[0].client_info.android_client_info.package_name;
    assert.strictEqual(isValidAndroidPackageName(pkg), true);
  });

  // ---- Test: Certificate hash in google-services.json ----
  test("google-services.json: certificate hash valid SHA-1", () => {
    const fs = require("fs");
    const gs = JSON.parse(fs.readFileSync("app/google-services.json", "utf8"));
    const hash = gs.client[0].oauth_client[0].android_info.certificate_hash;
    assert.strictEqual(isValidSha1Fingerprint(hash), true);
  });
});
