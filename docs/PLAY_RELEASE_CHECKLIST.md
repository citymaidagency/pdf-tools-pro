# Android release runbook

## Signing and publication

1. Review the [verification report](TESTING.md), [security review](SECURITY.md) and [development status](../DEVELOPMENT_STATUS.md). Keep version codes monotonic. Confirm the package com.citymaidagency.pdftoolspro is available in the publisher account.
2. Use Android Studio's Generate Signed Bundle wizard or keytool to generate an upload key outside the checkout. Protect the store and key passwords separately. Back up securely. Register Play App Signing with the intended owner.
3. Add repository secrets UPLOAD_STORE_BASE64 (base64 of the upload store), UPLOAD_STORE_PASSWORD, UPLOAD_KEY_ALIAS and UPLOAD_KEY_PASSWORD. Do not enter signing data in code, issue comments or logs. Protect main and review workflow edits.
4. Run Android verification on trusted main after approval. CI builds PDF-Tools-Pro-release.aab only when signing is configured. Locally, point UPLOAD_STORE_FILE to the absolute store path and provide the password and alias environment variables above. Run `./gradlew :app:bundleRelease`. Check the upload certificate and test generated splits with bundletool.
5. Verify [Play target requirements](https://developer.android.com/google/play/requirements/target-sdk), 16 KB library support, dependency licenses, native debug symbols, privacy and all SDK disclosures against the exact release. Upload to internal testing, review Pre-launch reports, address failures, then use closed testing and staged rollout as applicable. Never distribute the debug installer as a release.

## Google services

- For ad QA, build `./gradlew :app:assembleDebug -PtestAds=true` and opt in under Settings. This uses [Google sample IDs](https://developers.google.com/admob/android/test-ads). Test UMP error, refusal, consent choices and offline behavior. The banner is at the end of Home. A native placement is at the end of Settings. Rewarded access changes colors for the session. Interstitial eligibility occurs on leaving a result after at least four completions with a four-minute minimum interval. It never gates processing.
- Production ad requests are disabled. Before enabling them, register the app and units, configure UMP messages, implement release-only publisher IDs for application and units, review [placement guidance](https://support.google.com/admob/answer/6066980) and verify that Premium suppresses every format. Audit native creative and video layout, privacy choices and revocation. Keep app-open ads off.
- Billing is dormant with a blank product. Configure one non-consumable INAPP product and eligible license testers first. Supply the matching Gradle property premiumProduct only for a controlled build. Verify pricing, pending transactions, acknowledgement, cancellations, restoration, refund, offline cache and entitlement security. No live subscription configuration is included.
- No Firebase project, custom backend or paid PDF service is needed. Check UMP, Mobile Ads, ML Kit, Play services and Billing data use even when a placement is disabled.

## Data Safety and declarations

- [ ] Supply publisher name, support address, rights contact, effective date and a public privacy policy URL. Review [privacy](../app/src/main/assets/privacy.txt) and [terms](../app/src/main/assets/terms.txt) drafts and localize final text.
- [ ] Inventory data leaving the device by testing the final signed build and consulting each SDK's current disclosures. Include device IDs, diagnostics, IP-derived location, app activity, consent and purchases where applicable. Document purposes, retention, sharing, optionality, deletion, security and regional controls.
- [ ] Verify no document contents, names, extracted text, signatures or passwords enter SDK calls. Describe user-directed sharing, printing, clipboard, provider access and local deletion separately.
- [ ] Declare ad presence and advertising ID usage to match the final merged manifest and behavior. Check target audience, content rating, app access without login, purchase declarations, permissions, country availability, testing requirements and policy center notices.
- [ ] Audit all licenses and transitive notices. No paid API or copyleft PDF engine was selected. [PDFBox Android](https://github.com/TomRoush/PdfBox-Android/blob/master/LICENSE.txt) and [Tesseract4Android](https://github.com/adaptech-cz/Tesseract4Android) provide permissive core licensing with additional component terms. Preserve [model credits](../app/src/main/assets/tessdata/LICENSE.txt), include applicable license texts and confirm commercial SDK terms before distribution.

## Store copy for validation

**Title** PDF Tools Pro – All in One

**Short description** Scan, merge, split, compress and organize PDF files on your Android device.

**Full description**

Turn photos into a PDF, combine several files, or save the pages you need. Use the camera or import pictures, adjust the image and choose a PDF or image output. Review recognized text before copying, editing or saving it.

Read documents, add page numbers and watermarks, draw a signature or fill supported text fields. Save a password-protected copy or unlock a PDF using its owner password. Keep frequently used tools and documents in Favorites.

Core tools work locally without an account. Smart scan can require a Google Play services download. Export or share files with apps you choose. Compression turns pages into images and can remove selectable text and interactive features. Always keep your originals. Handwritten marks are visual signatures. OCR accuracy varies.

## Artwork and screenshots

- Use the red folded-page mark in app/src/main/res/drawable/mark.xml. The project includes legacy and adaptive launcher resources and a splash theme. Prepare the store icon as a 512 × 512 sRGB PNG, full red background and centered white mark. Check the mask and contrast in Play Console.
- Feature artwork should be 1024 × 500, opaque RGB, red background with folded paper and a clear white heading. Keep key artwork inside the central 80 percent. Avoid pricing claims and tiny UI text.
- Capture genuine phone and tablet screens in portrait, including Home, reading, scan, compression results, private files and dark theme. Use synthetic inputs. Check Bengali and Hindi line wraps. Remove notifications, private information and test ads. CI captures light and dark emulator views for review. Prepare localized assets and verify dimensions in Play Console before submission.
