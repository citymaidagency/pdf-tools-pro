# Development status
Source-only initial implementation, not production-ready. No Android SDK/Gradle available in authoring environment; compilation and runtime behavior unverified.

Implemented in source: merge, extract ranges, remove, reorder/duplicate, rotate, image-to-PDF, text extraction, password protection/removal, page numbers, text watermark, title editing, metadata report, raster compression, grayscale, single-page JPG/PNG export, ASCII text-to-PDF, Latin image OCR. Search, favorites, local operation history, dark theme, SAF file selection and save, background processing, debug CI, page parser unit tests.

Remaining: full PDF viewer, camera scanner, crop/resize, annotation, signature, forms, image watermark, Office conversions, Bengali/Hindi OCR and UI localization, file manager, cancellation and lifecycle resilience, compression comparison, AdMob/UMP, Billing, release signing/AAB, store assets, privacy policy, comprehensive tests and accessibility review. No ads or purchases are active. Temporary output may survive process termination; add startup cleanup and lifecycle handling. Raster output loses interactive features. Test encrypted and malformed inputs, memory pressure, page geometry and resource inheritance. Validate PDFBox API compatibility and Compose build in CI. Never publish before passing tests.

Codex next task: inspect source, generate Gradle wrapper, run CI, fix compilation/runtime issues, implement remaining features in separate tested commits. Keep originals safe and do not claim unsupported conversions. Use official test ad IDs only; configure production credentials later.

## v0.2.0 increment
Added source for page-by-page PDF viewer (render quality control, not pinch zoom), multi-page camera/gallery scanner with reorder/remove/export, editable Latin OCR with copy/share/TXT, crop margins, resize canvas (does not scale content), PDF text note, and private imported PDF library with search/rename/delete/share/export/external open. Existing tools and CI retained. No build or device tests executed. Scanner edge detection, perspective correction, filters, signatures, full annotation editor, Bengali/Hindi OCR, Office conversions, ads and billing remain unfinished. Scanner cache and pending activity results need lifecycle/cleanup hardening. PDF viewer currently copies source per render; optimize later. Validate FileProvider camera grants and PDFBox APIs in CI. Library imports copies and does not index all device files.

## v0.3.0 additions (not compiled)
- Visual handwritten signature, fixed bottom-right placement, selected page; not cryptographic signing.
- Scanner color, grayscale and threshold black/white output. No edge detection or perspective correction.
- Hindi Devanagari OCR option in OCR editor; Bengali OCR not implemented.
- Partial Bengali/Hindi tool and navigation labels; other UI remains English; saved preference currently loads when Settings opens.
- Opt-in test banner and UMP consent flow; Play Billing connection diagnostic only. No real purchases, entitlement, ad removal, production ads or subscriptions.
- Existing v0.2.0 files retained; runtime regression testing pending.
- Android SDK/Gradle unavailable here; no APK or test execution. Office conversion, advanced annotations, full localization, production monetization and release signing remain outstanding.

## v0.4.0 (uncompiled)
- Added Google ML Kit smart scanner path with auto crop/perspective UI supplied by Play services; legacy scanner retained. Initial component download/device support required.
- Bundled Debian Bengali Tesseract model and copyright notice; Tesseract4Android integration, not tested on Android. Dependency resolution must be verified.
- Added text form field filling and positioned ASCII text stamping. Not a full visual editor.
- Extended Bengali/Hindi UI labels; localization remains incomplete (dynamic messages, hints, SDK UI).
- Added explicit test interstitial and rewarded previews, not production placements; no actual reward entitlement. Existing banner retained.
- Added Play Billing one-time `remove_ads` product query, purchase, acknowledgement, restore and local ownership cache. Configure product in Play Console; server-side verification absent. Banner ownership refresh may require reopening settings. No real purchases tested.
- Disabled cleartext traffic. Existing file handling retained; full security audit and memory/cancellation hardening remain outstanding.
- No Android SDK/Gradle available here. Build, lint, tests and device behavior unverified. No APK/AAB or GitHub changes.

## 0.5.0 release preparation
Added tool category labels, additional Bengali/Hindi strings, in-app draft privacy/terms, age-based result cache cleanup, bounded copies in selected paths, known-size input validation, and release/testing documentation. Existing source files retained. No Android build or runtime tests performed. Size checks are partial (unknown-length PDF streams can bypass metadata validation); localization is partial; no reliable Office conversion or full visual editor added. Production ads, billing verification, final legal text, signing, current Play compliance and device tests remain blockers. Existing scanner and OCR implementation not independently verified.
