# Verification report

## How to reproduce

Run the commands in [README](../README.md). Hosted CI uses Ubuntu, JDK 17, SDK 37 and the project's Gradle wrapper. Local development here used the Android Studio runtime and cached Gradle 9.6.0 on Windows. Wrapper generation succeeded. The local app build could not resolve Google's Android plugin through the restricted network. Hosted runners provide the authoritative builds.

## Automated coverage

The [first successful PR workflow](https://github.com/citymaidagency/pdf-tools-pro/actions/runs/50270053029) for bacbdba verified debug compilation, 8 JVM tests, lint with warnings, 11 Android tests on API 34, APK upload and app startup. The follow-up suite adds two tests for basic HTML, long text, metadata, crop, private file import and failed-operation rollback. See the checks on [PR 2](https://github.com/citymaidagency/pdf-tools-pro/pull/2) for the current version. CI uploads HTML reports and emulator captures under verification-reports.

- JVM tests use synthetic streams and page lists. Cases cover header validation, path-like input, unknown-length byte limits, invalid and duplicate page ranges, bounded expansion, deleting all pages and savings calculations.
- Instrumentation creates synthetic PDFs, bitmaps and an in-memory Room database. It compares page geometry, order, extraction, deletion, rotation, duplication, merge and split. It checks rejected passwords, encryption and decryption, truncated input, cancellation and a 500-page case.
- Raster tests create image PDFs and decode output. Each compression level must produce a readable, non-growing result. Editing tests exercise scan filters, notes, numbering, image watermark, signature and resize. OCR checks printed English digits and the presence of Bengali and Devanagari characters. This is a smoke test, not a benchmark of language accuracy.
- The Android job turns off both network transports in a disposable emulator. It checks network availability and performs processing. App startup and screenshots are separate from engine tests.

## Manual release matrix still required

1. Android 7, Android 17, a low-memory phone and a tablet. Include 16 KB page sizes and 32-bit hardware if distributed. Verify initialization, orientation, process death, disk pressure and cancellation during every expensive operation.
2. File pickers from local and third-party providers. Test unavailable or dishonest metadata, revoked access, interrupted export, external share/open, camera cancellation and multi-selection. Confirm no changes to the external original.
3. Check rotated and cropped pages, non-Latin fonts, permissions, interactive forms, complex annotations, digital signatures and high-resolution photos. Compare visual fidelity and size across compression levels. Review OCR against human transcriptions.
4. Test consent and purchases with test accounts, disabled networking and ad failures. Confirm no document content is transmitted. Inspect accessibility, dynamic type, localized layouts and the signed release on internal tracks.
