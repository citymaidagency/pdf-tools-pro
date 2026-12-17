plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
 namespace = "com.citymaidagency.pdftoolspro"
 compileSdk = 35
 defaultConfig { applicationId = "com.citymaidagency.pdftoolspro"; minSdk = 24; targetSdk = 35; versionCode = 5; versionName = "0.5.0" }
 buildFeatures { compose = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation("cz.adaptech.tesseract4android:tesseract4android:4.8.0")
 implementation("com.google.android.gms:play-services-mlkit-document-scanner:16.0.0")
 implementation("androidx.core:core-ktx:1.15.0")
 implementation("com.google.android.gms:play-services-ads:23.6.0")
 implementation("com.google.android.ump:user-messaging-platform:3.1.0")
 implementation("com.android.billingclient:billing-ktx:7.1.1")
 implementation("com.google.mlkit:text-recognition-devanagari:16.0.1")
 implementation("androidx.activity:activity-compose:1.10.1")
 implementation(platform("androidx.compose:compose-bom:2025.02.00"))
 implementation("androidx.compose.material3:material3")
 implementation("com.tom-roush:pdfbox-android:2.0.27.0")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
 implementation("com.google.mlkit:text-recognition:16.0.1")
 testImplementation("junit:junit:4.13.2")
}
