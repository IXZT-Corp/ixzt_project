# Firebase API Key Restrictions (IXZT-SEC-010)

## Ringkasan

Firebase API Key tersimpan dalam `app/google-services.json` dan dapat diekstrak dari APK. Nilai key sengaja tidak dicantumkan di dokumen ini. Tanpa pembatasan, key ini dapat digunakan oleh aplikasi atau website mana saja untuk mengakses layanan Firebase.

## Langkah Konfigurasi di Google Cloud Console

### 1. Buka Google Cloud Console

- Kunjungi: https://console.cloud.google.com/
- Pilih project: `gen-lang-client-0067155331` (project ID dari google-services.json)
- Buka menu: **APIs & Services > Credentials**

### 2. Edit API Key yang ada

Cari API key dengan nama yang terkait dengan Firebase Android. Klik edit.

### 3. Application Restrictions

Pilih **Android apps** dan tambahkan:

| Field | Nilai |
|-------|-------|
| Package name | `com.aistudio.ixzt.kmxvpq` |
| Certificate SHA-1 fingerprint (debug) | `ead3b3286e7eb632c5ef0583b3cc882e8bc5823b` |
| Certificate SHA-1 fingerprint (release) | [Hasilkan dari keystore release] |
| Certificate SHA-256 fingerprint (debug) | [Hasilkan dari debug.keystore] |
| Certificate SHA-256 fingerprint (release) | [Hasilkan dari my-upload-key.jks] |

#### Menghasilkan SHA-1/SHA-256 dari keystore:

```bash
# Debug keystore
keytool -list -v -keystore debug.keystore -alias androiddebugkey -storepass android -keypass android

# Release keystore
keytool -list -v -keystore my-upload-key.jks -alias upload -storepass <STORE_PASSWORD> -keypass <KEY_PASSWORD>
```

### 4. API Restrictions

Pilih **Restrict key** dan centang hanya API berikut:

| API | Diperlukan untuk |
|-----|-----------------|
| Firebase Authentication API | Autentikasi pengguna |
| Cloud Firestore API | Database Firestore |
| Firebase Cloud Storage API | Penyimpanan media |
| Firebase Cloud Messaging API | Push notifikasi |

**Jangan centang** API yang tidak diperlukan (misal: Google Maps API, YouTube API, Google Drive API, dll.)

### 5. Simpan perubahan

Klik **Save** untuk menyimpan konfigurasi pembatasan.

### 6. Rotasi API Key (disarankan)

Karena API key lama sudah terkena risiko ekstraksi dari APK, segera:

1. Buat API key baru di Google Cloud Console
2. Terapkan semua pembatasan pada key baru
3. Perbarui `google-services.json` dengan key baru
4. Perbarui `.env` dengan key baru
5. Nonaktifkan key lama setelah verifikasi

## Pemetaan SHA-1/SHA-256 per Layanan

| Layanan | SHA-1 | SHA-256 | Keterangan |
|---------|-------|---------|------------|
| Firebase Auth | Diperlukan | Diperlukan | Verifikasi identitas aplikasi |
| Firestore | Diperlukan | Diperlukan | Akses database |
| Storage | Diperlukan | Diperlukan | Upload/download media |
| FCM | Diperlukan | Diperlukan | Push notification |

## Audit Firebase Security Rules

File `firestore.rules` telah di-audit. Temuan:

### Keamanan yang baik:
1. **Global safety net**: `allow read, write: if false` untuk `/{document=**}` (line 6-8) — semua dokumen ditolak secara default
2. **Helper functions**: `isSignedIn()`, `isPermanentDev()`, `isValidId()`, `isValidUsername()` terdefinisi dengan benar
3. **Username rules**: `allow update: if false` mencegah overwrite username oleh pengguna lain
4. **View-once rules**: `viewedByUids` subset integrity dicegaksa (terdapat diff check)

### Rekomendasi perbaikan:
1. Pastikan setiap collection memiliki aturan `get`, `create`, `update`, `delete` yang eksplisit
2. Jangan pernah menggunakan `allow read, write: if true` tanpa validasi
3. Audit ulang setelah menambahkan collection baru

## Verifikasi Pembatasan API Key

Setelah konfigurasi selesai, verifikasi:

1. **Coba akses dari aplikasi lain** — API key harus ditolak karena package name tidak cocok
2. **Coba akses API yang tidak diizinkan** — harus ditolak karena API restriction
3. **Periksa Google Cloud Audit Logs** — lihat penggunaan API key
4. **Periksa quota** — pastikan tidak ada lonjakan usage yang mencurigakan

## File yang Terlibat

| File | Peran |
|------|-------|
| `app/google-services.json` | Berisi API key dan konfigurasi Firebase (jangan commit perubahan key) |
| `.env.example` | Placeholder untuk FIREBASE_API_KEY |
| `.gitignore` | `.env` sudah di-include (key tidak akan tercommit) |
| `app/build.gradle.kts` | Secrets Gradle Plugin sudah dikonfigurasi |
| `firestore.rules` | Aturan keamanan Firestore (di-audit) |
| `AppCheckHelper.kt` | Inisialisasi Firebase App Check |

## Peringatan

- **Jangan pernah commit** `.env` atau file yang berisi API key asli
- **Jangan pernah share** API key melalui email, chat, atau dokumentasi publik
- API key yang sudah diekstrak harus **dirotasi segera**
- `.env.example` hanya berisi placeholder, bukan key asli
