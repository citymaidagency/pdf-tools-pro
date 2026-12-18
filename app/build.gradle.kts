plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val signingPath = System.getenv("UPLOAD_STORE_FILE")
val product = providers.gradleProperty("premiumProduct").orNull.orEmpty()
require(product.matches(Regex("[a-z0-9._]*")))
val subscription = providers.gradleProperty("subscriptionProduct").orNull.orEmpty()
val basePlan = providers.gradleProperty("subscriptionBasePlan").orNull.orEmpty()
require(subscription.matches(Regex("[a-z0-9._]*")))
require(basePlan.matches(Regex("[a-z0-9-]*")))
require(subscription.isEmpty() == basePlan.isEmpty())
val liveAds = providers.gradleProperty("liveAds").orNull.toBoolean()
val adApp = providers.gradleProperty("adAppId").orNull.orEmpty()
val adBanner = providers.gradleProperty("adBannerId").orNull.orEmpty()
val adInterstitial = providers.gradleProperty("adInterstitialId").orNull.orEmpty()
val adReward = providers.gradleProperty("adRewardId").orNull.orEmpty()
val adNative = providers.gradleProperty("adNativeId").orNull.orEmpty()
if (liveAds) {
    require(listOf(adApp, adBanner, adInterstitial, adReward, adNative).all {
        it.matches(Regex("ca-app-pub-[0-9]{16}[~/][0-9]{10}")) && !it.contains("3940256099942544")
    }) { "Live ads require valid publisher IDs" }
    require(adApp.contains('~') && listOf(adBanner, adInterstitial, adReward, adNative).all { it.contains('/') })
}
android {
    namespace = "com.citymaidagency.pdftoolspro"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.citymaidagency.pdftoolspro"
        minSdk = 24
        targetSdk = 37
        versionCode = 10
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "PREMIUM_ID", "\"$product\"")
        buildConfigField("String", "SUBSCRIPTION_ID", "\"$subscription\"")
        buildConfigField("String", "BASE_PLAN", "\"$basePlan\"")
        manifestPlaceholders["adsApplicationId"] = if (liveAds) adApp else "ca-app-pub-3940256099942544~3347511713"
        buildConfigField("boolean", "LIVE_ADS", liveAds.toString())
        buildConfigField("String", "BANNER_ID", "\"$adBanner\"")
        buildConfigField("String", "INTERSTITIAL_ID", "\"$adInterstitial\"")
        buildConfigField("String", "REWARD_ID", "\"$adReward\"")
        buildConfigField("String", "NATIVE_ID", "\"$adNative\"")
        buildConfigField("boolean", "TEST_ADS", "false")
    }
    if (!signingPath.isNullOrBlank()) {
        signingConfigs.create("upload") {
            storeFile = file(signingPath)
            storePassword = System.getenv("UPLOAD_STORE_PASSWORD")
            keyAlias = System.getenv("UPLOAD_KEY_ALIAS")
            keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")
        }
    }
    buildTypes {
        debug {
            manifestPlaceholders["adsApplicationId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("boolean", "LIVE_ADS", "false")
            buildConfigField("boolean", "TEST_ADS",
                providers.gradleProperty("testAds").orNull.toBoolean().toString())
        }
        release {
            if (!signingPath.isNullOrBlank()) signingConfig = signingConfigs.getByName("upload")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    bundle { language { enableSplit = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging.resources.excludes += setOf("META-INF/DEPENDENCIES", "META-INF/versions/9/OSGI-INF/MANIFEST.MF")
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation(platform("androidx.compose:compose-bom:2026.03.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.datastore:datastore-preferences:1.2.1")
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    // Keep the Android port's crypto stack aligned instead of its older transitive versions.
    constraints {
        implementation("org.bouncycastle:bcprov-jdk15to18:1.84")
        implementation("org.bouncycastle:bcpkix-jdk15to18:1.84")
        implementation("org.bouncycastle:bcutil-jdk15to18:1.84")
    }
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")
    implementation("com.google.android.gms:play-services-mlkit-document-scanner:16.0.0")
    implementation("com.google.mlkit:text-recognition-devanagari:16.0.1")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.android.gms:play-services-ads:25.2.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    implementation("com.android.billingclient:billing:8.3.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
}

