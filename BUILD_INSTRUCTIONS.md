# BUILD_INSTRUCTIONS — Build APK DompetKu via GitHub Actions

Panduan ini memungkinkan Anda membangun file APK **DompetKu** secara penuh di cloud menggunakan **GitHub Actions** tanpa perlu menginstal Android Studio atau Android SDK di Windows.

## 1. Menjalankan Project di Antigravity

- Buka folder `e:\Projects\Dompetku` di Antigravity.
- Seluruh source code, Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`), dan workflow CI/CD sudah tersedia di dalam workspace.

## 2. Membuat Repository GitHub & Push Project

1. Buat repository baru di GitHub (misalnya `DompetKu`), biarkan kosong tanpa README/gitignore tambahan.
2. Jalankan perintah berikut di terminal (di dalam folder `e:\Projects\Dompetku`):
   ```powershell
   git init
   git add .
   git commit -m "Initial commit DompetKu Android app"
   git branch -M main
   git remote add origin https://github.com/<USERNAME_GITHUB>/DompetKu.git
   git push -u origin main
   ```

## 3. Menjalankan GitHub Actions

1. Setelah `git push`, buka tab **Actions** di repository GitHub Anda.
2. Workflow **`Android Debug Build`** (`.github/workflows/android-build.yml`) akan berjalan otomatis pada setiap `push` ke branch `main` atau `master`, atau dapat dijalankan manual via tombol **Run workflow**.
3. Workflow akan:
   - Menyiapkan JDK 17 & Android SDK di runner Ubuntu.
   - Menjalankan unit test (`./gradlew testDebugUnitTest`).
   - Menjalankan lint (`./gradlew lintDebug`).
   - Mengompilasi APK (`./gradlew assembleDebug`).
   - Mengubah nama output menjadi `DompetKu-debug.apk` dan mengunggahnya sebagai **Artifact**.

## 4. Mengunduh & Menginstal APK di Android

1. Buka run workflow yang berstatus hijau (sukses) di tab **Actions**.
2. Gulir ke bagian **Artifacts** di bagian bawah halaman.
3. Klik **`DompetKu-debug`** untuk mengunduh file ZIP berisi `DompetKu-debug.apk`.
4. Ekstrak file ZIP, kirim `DompetKu-debug.apk` ke HP Android Anda, lalu ketuk untuk menginstal (aktifkan *Izinkan instalasi dari sumber tidak dikenal* jika diminta).

## 5. Membuat Signed Release APK / AAB

Workflow `.github/workflows/android-release.yml` disiapkan untuk build rilis bertanda tangan (*signed*):

1. Buat keystore secara lokal (jika memiliki `keytool` dari JDK):
   ```powershell
   keytool -genkey -v -keystore dompetku-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias dompetku
   ```
2. Konversi keystore ke Base64:
   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("dompetku-release.jks")) | Set-Clipboard
   ```
3. Tambahkan **Repository Secrets** di GitHub (`Settings > Secrets and variables > Actions`):
   - `KEYSTORE_BASE64`: isi Base64 dari `.jks`
   - `KEYSTORE_PASSWORD`: password keystore
   - `KEY_ALIAS`: alias key (mis. `dompetku`)
   - `KEY_PASSWORD`: password key
4. Jalankan workflow **`Android Release Build`** secara manual (atau push tag `v*`, mis. `v1.0.0`) untuk mendapatkan artifact `DompetKu-release.apk` dan `DompetKu-release.aab`.
