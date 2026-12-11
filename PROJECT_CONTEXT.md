# PROJECT_CONTEXT — DompetKu

## Arsitektur & Teknologi

DompetKu menggunakan arsitektur **MVVM + Repository** yang modular dan ringan:

- **Bahasa**: Kotlin 2.0.21
- **UI**: Jetpack Compose + Material 3 (Dark Mode default dengan tema navy gelap & ungu/violet, serta Light Mode)
- **Navigasi**: Navigation Compose (5 menu Bottom Navigation: Beranda, Transaksi, Anggaran, Laporan, Pengaturan + layar Kelola Dompet)
- **Database Lokal**: Room Database 2.6.1 dengan Kotlin Flow & Coroutines
- **Preferensi**: Jetpack DataStore Preferences (tema, format tanggal, format Rupiah, hash PIN SHA-256)
- **Export**:
  - `XlsxExporter`: Generator OpenXML `.xlsx` murni berbasis `ZipOutputStream` tanpa dependency berat seperti Apache POI.
  - `PdfExporter`: `android.graphics.pdf.PdfDocument` & `PrintManager`.
- **Backup/Restore**: Serialisasi JSON melalui Android Storage Access Framework (`CreateDocument` & `OpenDocument`).
- **Build System**: Gradle 8.9 Kotlin DSL + Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`).
- **CI/CD**: GitHub Actions (`android-build.yml` & `android-release.yml`).

## Struktur Project

```text
DompetKu/
├── .github/workflows/
│   ├── android-build.yml
│   └── android-release.yml
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/dompetku/
│       │   │   ├── DompetKuApp.kt
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/
│       │   │   │   ├── dao/
│       │   │   │   ├── database/
│       │   │   │   ├── entity/
│       │   │   │   ├── preferences/
│       │   │   │   └── repository/
│       │   │   ├── domain/
│       │   │   │   ├── FinanceCalculator.kt
│       │   │   │   ├── FinanceModels.kt
│       │   │   │   ├── Formatters.kt
│       │   │   │   └── export/
│       │   │   │       ├── BackupManager.kt
│       │   │   │       ├── PdfExporter.kt
│       │   │   │       └── XlsxExporter.kt
│       │   │   ├── navigation/
│       │   │   └── ui/
│       │   │       ├── MainViewModel.kt
│       │   │       ├── budgets/
│       │   │       ├── components/
│       │   │       ├── dashboard/
│       │   │       ├── reports/
│       │   │       ├── settings/
│       │   │       ├── theme/
│       │       │       ├── transactions/
│       │       │       └── wallets/
│       │   └── res/
│       └── test/
├── gradle/wrapper/
├── gradlew
├── gradlew.bat
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```
