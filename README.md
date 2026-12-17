# PDF Tools Pro — development source
Native Android Kotlin / Compose project. Import in Android Studio with JDK 17, SDK 35 and Gradle 8.9. No Gradle wrapper binary included; use installed Gradle or generate wrapper with `gradle wrapper --gradle-version 8.9`. CI installs Gradle automatically.

Run `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`. GitHub Actions uploads the debug APK on successful build. No build has been executed in the authoring environment.

Core processing uses PDFBox Android, Android PdfRenderer and bundled Latin ML Kit OCR. All operations are local. Raster compression/grayscale flatten pages and can increase file size. Text creation and watermark are ASCII only. Password removal requires owner authorization. Review dependency licenses before distribution.

See DEVELOPMENT_STATUS.md before publishing.

Version 0.2.0 adds viewer, scanner, editable Latin OCR, basic PDF editing and local PDF library. See DEVELOPMENT_STATUS.md for limitations. Run existing CI before installing or distributing.

### v0.3.0 development notes
Use `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` with JDK 17, Gradle 8.9 and Android SDK 35. GitHub Actions is included. Test advertising is opt-in from Settings; production IDs, consent configuration and Play Billing product/entitlement implementation are required before release. See DEVELOPMENT_STATUS.md for limitations. Never publish this unverified build as production.

### v0.4.0 configuration
Run existing GitHub Actions before release. Verify Tesseract4Android dependency and native ABI compatibility, Bengali OCR accuracy, Play services scanner on supported devices, and all old PDF operations. Ads are Google test IDs only. Configure Play Console one-time product `remove_ads` for license testers; do not enable production monetization until consent, entitlement verification, ad suppression and policy checks pass. See DEVELOPMENT_STATUS.md for limitations.

## v0.5.0 release preparation
See `docs/CODEX_TESTING_PROMPT.md` and `docs/PLAY_RELEASE_CHECKLIST.md`. In-app legal drafts require publisher review. This is not a verified release.
