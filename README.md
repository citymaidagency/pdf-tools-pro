# PDF Tools Pro — All-in-One PDF Tools

Android 7.0+ · com.citymaidagency.pdftoolspro · Kotlin and Jetpack Compose

Documents are processed locally. No account or developer server is required. See [development status](DEVELOPMENT_STATUS.md), [testing](docs/TESTING.md), [security](docs/SECURITY.md) and [release instructions](docs/PLAY_RELEASE_CHECKLIST.md). This is a development project.

## Install the debug build

Open **Actions → Android verification** on the development branch, choose a successful run and download the **PDF-Tools-Pro-debug.apk** artifact. Sign in to GitHub if prompted. Extract the ZIP, then open the APK on a test device or connect a test device and run `adb install -r PDF-Tools-Pro-debug.apk`. A debug build from another runner may use a different key. Export any needed files before uninstalling an earlier build.

## Build from source

Open the repository root in a recent Android Studio supporting AGP 9.2.1. Use JDK 17, SDK platform 37 and Build Tools 36.0.0. Allow Gradle to resolve dependencies on the first run. Set ANDROID_HOME or use Android Studio's untracked local.properties. On Windows use gradlew.bat.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest
```

The local APK is at `app/build/outputs/apk/debug/app-debug.apk`. The second command needs a device or emulator. CI also installs the app on a disposable emulator, with Wi-Fi and mobile data disabled, and collects reports.

## Working with files

- Pick a tool and select PDF, JPG or PNG documents using Android's picker. Imports are private copies stored until you delete them under Files. The picker can access third-party providers that need a network.
- Results appear at the top of the tool and under Files. Use the save icon to export a copy to another location. Deleting an app copy does not delete an external original.
- Pages start at 1. Use expressions such as `1,3-5`. Split creates one PDF per page. Reorder expects all original pages. Use PDF details to find supported form field names.
- Start with the regular camera or gallery for offline scanning. Smart scan uses [Google Play services](https://developers.google.com/ml-kit/vision/doc-scanner/android) and may need an initial download. Review OCR text before exporting.
- Keep originals of signed, annotated and interactive PDFs. Compression, grayscale and resize may discard document features. Review each result.

## Architecture

`MainActivity` owns Android entry points. Compose observes `Workspace` and Room flows. `Repository` stages private copies and finalizes outputs with Room transactions. `PdfEngine`, imaging and recognition code run on workers. The UI catalog defines tools and accepted formats. `AdManager` handles consent, test ads and optional billing separately from the processing engine.
