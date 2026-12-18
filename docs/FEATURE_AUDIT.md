# Feature audit and release gates

Baseline b6e041e, development branch dev/android-offline-tools. This review follows the UI entry points through Tool, Workbench, Workspace, Repository and PdfEngine. Runtime evidence is recorded in TESTING.md and CI.

| Feature | Status | Scope |
| --- | --- | --- |
| Reader, print | Implemented | Android renderer and print framework. Encrypted files need unlocking first. |
| Merge, split, extract, delete, duplicate, reorder, rotate | Implemented | PDFBox. Split creates individual files. Complex inherited resources and annotations require corpus testing. |
| Compress, grayscale | Partial | Raster output flattens interactive content. Compression retains original bytes when the result grows. |
| Image to PDF, PDF to JPG/PNG, JPG/PNG conversion, resize and compress images | Implemented | Bounded image decoding. PDF image export renders selected pages. |
| Crop, resize PDF | Partial | Crop changes the visible box and is reversible. Resize scales page contents. Verify rotated pages and forms. |
| Page numbers, watermark, image watermark, text, signature, highlight and notes | Partial | Visual overlays and text notes. Highlight is a positioned rectangle. Drawn signatures have no cryptographic trust. |
| Protect and unlock | Implemented | Owner password required for removal. Verify encryption and permissions on representative external PDFs. |
| Metadata, text form filling | Partial | Title and author, text fields only. No XFA, checkboxes or digital signing. |
| Text extract and text to PDF | Implemented | Text extraction depends on embedded text. Scan OCR is a separate action. |
| HTML to PDF | Partial | Android styled text subset. No CSS layout, scripts or remote images. |
| Camera, gallery scan, enhancement | Partial | Camera intent and gallery work locally. Smart scan requires Play services. Manual correction uses symmetric crop and keystone controls. |
| English, Bengali, Hindi OCR | Implemented | Bundled models, synthetic smoke tests. Real scan accuracy remains unmeasured. |
| Files, search, favorites, history, preferences, localization | Implemented | Private copies and explicit SAF export. External document providers may require network. |
| Ads and consent | Configurable | Google test IDs for debug. Production IDs require publisher configuration and UMP setup. |
| Lifetime and subscription | Configurable | Play Billing query, purchase, acknowledgement, restore and subscription management. Requires Play Console products and licensed testing. |
| Office conversion | Unavailable | No Office conversion buttons. PDFBox is not a Word, Excel or PowerPoint layout reconstruction engine. |

## Library review

PDFBox Android uses Apache 2.0 for its main code. Tesseract and the bundled Bengali model use Apache 2.0 with component notices. Review transitive Bouncy Castle and native library notices. Google SDKs have separate terms. See the bundled licenses and SECURITY.md.

An Office conversion library must be evaluated for Android support, document fidelity, commercial rights, memory and file size before integration. No paid SDK or server conversion has been added.

## Release gates

Run CI for every change. Verify API 24 and current Android, 16 KB native page sizes, low memory, cancellation, malformed documents, page fidelity, camera and SAF providers on real devices. Audit the merged release manifest and SDK traffic. Review the Bouncy Castle trust-manager lint warning and third-party advisories. Play Billing needs licensed testers, pending, renewal, cancellation, refund and restore scenarios.

Client-side purchase checks and cached access have tampering and revocation limitations. Strong fraud protection and real-time entitlement verification require a trusted backend using the Google Play Developer API. Core document processing remains offline.
