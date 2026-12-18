# PDF Tools Pro · development build 0.6.0

This is a development branch. Do not distribute to production.

## Scope

- Reconstructed the missing Android module after inspecting main, the separate app branch, and the source archive at 4543072. Reused its offline processing approach, tests, Bengali model and notice. Reworked lifecycle, inputs, library, engine, settings and UI.
- Native Kotlin, Compose Material 3, API 24–37, ViewModel, coroutines, Flow, Room, DataStore, Gradle wrapper and Android CI.
- Local library, user-selected exports, share/open intents, multi-select, favorites, tool search, history, progress and cooperative cancellation.
- Reader, print, merge, one-file-per-page split, page selection/deletion/duplication/reordering/rotation, margins, resizing, numbering, metadata, note annotation, visual highlight, signature, text overlay and image/text watermarks. AcroForm text fields only.
- Three raster compression profiles, grayscale, image/PDF conversions, JPG/PNG conversions, image resizing, text extraction and creation, basic styled HTML input.
- Camera intent, gallery, scan filters, manual symmetric trim and keystone correction, optional Play services smart scan, image/PDF export and local OCR. English and Hindi use bundled ML Kit models. Bengali uses Tesseract with bundled ben.traineddata. Recognition quality depends on print, script and capture.
- English, Bengali and Hindi UI resources and publisher drafts. Third-party license notices are English. System, external apps and SDK UI follow their own language settings.
- Test-only ads with UMP and a configurable Play one-time purchase. Ads and real payments are off in a default build.

## Verification

The local Gradle wrapper generation succeeded. Local dependency downloads were blocked. The [first full green PR run](https://github.com/citymaidagency/pdf-tools-pro/actions/runs/50270053029) built the debug APK, passed lint with warnings, ran 8 JVM tests and 11 Android 14 tests, and launched the app. Follow-up changes extend coverage to 13 Android tests, add localized legal drafts, update cryptography dependencies, exclude backups and keep locales in the base bundle. Use the latest PR checks for the current head. There is no signed release bundle.

## Remaining work and limitations

- No Word, Excel or PowerPoint conversion in either direction. PDF describes positioned content, rarely semantic structure. No tested Android offline layout engine or commercially cleared reconstruction engine was available. Plain text is exposed as TXT. Basic HTML uses Android styled text, without browser layout, JavaScript or remote resources.
- No backend, cloud sync, iOS, AI, dynamic ad configuration, subscriptions, app-open ads or passport compliance tool. Batch selection is available for relevant image operations. Premium adds ad suppression and optional gold accents. All document tools remain free.
- Visual signatures have no cryptographic trust. Cropping is reversible. Raster processing flattens pages. Complex forms, layers, inherited annotations, nonstandard page origins, rotation in placement tools, links, signatures and embedded fonts require corpus testing. Text overlay and watermark use rendered images. Password removal requires the owner password. The reader needs an unlocked copy.
- Input is bounded to 100 files and 256 MiB per import. Up to 10,000 source pages, 200 split/image outputs, 500 laid-out text pages, 500,000 text characters. Images are downsampled. Large or malformed input may exhaust resources. A process kill interrupts work. Cancellation happens between supported steps. SAF destinations may contain partial exports after failure.
- Exercise real low-memory devices, API 24 and 37, multi-window, rotation, backup/restore and process death, print providers, camera apps, TalkBack, regional translations and Play services. Verify SDK data flows, native 16 KB compatibility, dependency advisories and third-party notices before publication.
- Signing, final legal identity, support details, store listing media and release policy review remain external. Production ads need publisher IDs, UMP configuration and placement review. Purchases require a valid product and stronger verification, refund and offline entitlement testing.
