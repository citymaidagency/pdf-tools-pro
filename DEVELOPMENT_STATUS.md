# PDF Tools Pro — release candidate 1.0.0

## Implemented

- Native Kotlin and Compose Android app with local PDF and image processing, scanning, OCR, file history, favorites and English, Bengali and Hindi UI.
- Configurable AdMob banner, native, interstitial and rewarded placements with UMP consent. Public publisher IDs are set in Gradle properties. Live ads are opt-in for release builds; debug builds use Google test IDs.
- Optional Play Billing subscription and lifetime products, restore and subscription management. Product IDs must be configured in Play Console and the build.
- CI runs unit tests, lint and offline Android instrumentation. Signed bundles require upload-key secrets on trusted main.

## Verification

The [baseline CI run](https://github.com/citymaidagency/pdf-tools-pro/actions/runs/50330783741) verified commit 5149cc5 with 9 JVM tests, 13 Android tests and no lint errors. This branch changes consent and release configuration. Run the checks again for the exact commit before distribution.

## Remaining release gates

- Publish applicable AdMob privacy messages and test consent, ad placements, offline operation and premium suppression on devices.
- Configure real Play products and base plan, test through an internal track, and verify purchase, restore, expiry and refund behavior. Client-side entitlement checks have tampering and revocation limitations.
- Configure upload signing secrets, verify Play App Signing and upload a signed AAB. Complete identity verification, Play testing requirements, Data Safety and store declarations.
- Finalize publisher contact and public privacy policy. Review SDK traffic, native 16 KB compatibility, accessibility, low-memory behavior and real-device OCR and PDF fidelity.

## Limitations

Office conversion is unavailable. Raster compression and grayscale can flatten interactive content. Visual signatures have no cryptographic trust. Smart scan may need Google Play services downloads. See [feature audit](docs/FEATURE_AUDIT.md), [security review](docs/SECURITY.md), [monetization](docs/MONETIZATION.md) and [release checklist](docs/PLAY_RELEASE_CHECKLIST.md).

## Release preparation — December 19, 2026

- Internal version 10 is available to configured internal testers. No tester email list is configured.
- Version 11 adds an optional local age screen, gates advertising and billing for non-adult or skipped responses, and configures lifetime and monthly product IDs.
- Local debug APK, release bundle, 9 JVM tests and lint completed successfully. Lint reported 0 errors and 30 warnings. Version 11 has not yet been tested on a physical device.
- Play merchant payment profile, product creation and pricing, published UMP message, public privacy policy review, Data Safety and Families certification, closed testing and production access remain pending.
- Privacy policy and Data Safety review are in docs. Review legal claims and public contact before publication.
