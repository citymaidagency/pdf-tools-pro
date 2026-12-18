# Security and privacy review · development branch

## Findings and implemented controls

- The original archive accepted file paths and unbounded streams in several paths. Entry points now accept content URIs only. Incoming intents reject the app's own authority. SAF and the camera contract avoid broad storage and camera permissions. No app login, user document analytics, upload service or JavaScript engine is implemented.
- Inputs use a streaming byte limit independent of provider metadata. File type signatures and image dimensions are checked before processing. Import labels are sanitized, and paths use generated identifiers. FileProvider exposes only the private library and capture directory with URI grants. Android backup and cleartext traffic are disabled.
- Results are staged privately, recorded in a Room transaction and rolled back on failure. Job scratch is cleaned in finally and at startup. Old camera captures are pruned. The library intentionally persists inputs, outputs, OCR text and unlocked PDFs until removal. Clearing history does not remove files. Android app-private storage is the protection boundary. No additional encrypted vault or secure erasure is promised.
- Passwords stay in transient UI and worker state. The app does not log them or persist them in history. PDF protection requests a 256-bit encryption key from PDFBox. The owner password is required for removal. Cropping, notes and highlights must never be treated as redaction.
- Printing, exports, sharing, clipboard, external viewer, camera providers and online storage providers cross the private storage boundary. Permission grants to receivers can expose document content. The system may show thumbnails and keyboard services can process typed text.
- No signing material in source. Workflow signing is limited to trusted main. Keep review environments free of secrets. The public repository and downloadable CI artifacts are unsuitable for sensitive test cases.

## Open risks

The initial lint report flagged permissive trust-manager implementations inside PDFBox's transitive Bouncy Castle PKIX library. The app does not call those networking APIs or install a custom trust manager. The build now constrains the provider, utility and PKIX artifacts together to 1.84. Inspect the final dependency graph and remaining warnings before release. No lint error has been suppressed.

Treat PDFs as untrusted. Format checks are not full validation. Android PDF rendering and PDFBox run in the app process. Review malformed document resilience, parsers, native code, decompression bombs and resource exhaustion before distribution. Consider a separate isolated renderer process. Validate the upstream status of the older Android PDFBox port and its transitive dependencies, including cryptography providers. Verify the bundled OCR model checksum against the selected distribution and audit JitPack provenance.

Recheck the merged release manifest, actual SDK traffic, regional consent, Google Play purchase verification and upgrade behavior on-device. A local purchase cache is insufficient against tampering and cannot provide real-time revocation. Do not enable commercial products based on this review alone.

This is a source review with automated checks documented separately. Independent penetration testing, legal review and an external dependency audit remain outstanding.

References include [Android file sharing](https://developer.android.com/training/secure-file-sharing), [Storage Access Framework](https://developer.android.com/training/data-storage/shared/documents), [Play Billing security](https://developer.android.com/google/play/billing/security) and [Google UMP](https://developers.google.com/admob/android/privacy).
