# Release readiness

## v0.8.0

AdMob IDs and Play Billing product IDs can be configured at build time. Subscription and lifetime products are optional. All document tools remain available without purchases or network access. See MONETIZATION.md.

## v0.9.0

CI builds the debug APK, runs JVM tests and Android lint, then runs instrumented tests on an Android 14 emulator with networking disabled. The suite exercises PDF page operations, encryption, image conversion, compression, OCR, local history and failure rollback. The entitlement test covers cache expiry and clock rollback. CI results are required for the exact revision being released.

The audit in FEATURE_AUDIT.md documents partial features and conversion limitations. SECURITY.md records the remaining trust-manager warning and parser risks. Test real devices, Android 7 and current Android, low memory, native 16 KB page sizes, camera, accessibility and third-party storage before publishing.

## v1.0.0 publication gates

- Publisher AdMob IDs are configured. Publish applicable UMP messages and opt in to live release ads after testing consent and premium ad suppression.
- Create Play Console subscription and lifetime products. Test purchases and restoration through an internal track using licensed accounts. Verify pending, renewal, cancellation, refund and expiration.
- Provide upload signing secrets and generate a signed AAB on trusted main. Verify its certificate and Play App Signing setup.
- Finalize publisher identity, contact details, public privacy policy, Data Safety, ads and content declarations.
- Review the merged release manifest, dependency licenses, native compatibility and security findings. Review actual OCR accuracy and PDF fidelity.
- Complete Play Console's applicable testing requirements and review pre-launch reports. Publish only after publisher approval.

No store upload or live transaction has been performed by this project. A signed release requires the publisher's external configuration.

