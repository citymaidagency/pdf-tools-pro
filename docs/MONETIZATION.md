# Monetization configuration

The default build has no live ads or purchasable products. All PDF tools remain available offline. Premium removes ads and enables optional gold accents.

## Test

Build `./gradlew :app:assembleDebug -PtestAds=true` for Google demo ads. Settings requests UMP consent before loading ads. Banner, native, interstitial and rewarded placements use official demo units. Rewarded ads unlock session color only. Interstitials are limited to result transitions after four operations and a four-minute interval.

## Play Console

Create an active subscription product and a base plan. Configure its ID with `-PsubscriptionProduct=YOUR_PRODUCT_ID -PsubscriptionBasePlan=YOUR_BASE_PLAN`. The app selects the base plan without an introductory offer. For lifetime access create a non-consumable one-time product and supply `-PpremiumProduct=YOUR_PRODUCT_ID`. Product IDs must match the Play Console entries. Prices come from Play product details.

Upload a signed AAB to an internal test track and install through Google Play using a license tester account. Test purchase, pending state, restore, renewals, cancellation, expiration and refunds. Subscription access is cached for up to 72 hours after a successful Play query. The cache can be tampered with on compromised devices. Client-only checks cannot provide real-time revocation. For stronger verification use a trusted service with the Play Developer API.

## AdMob

Register the Android app and ad units in AdMob. Configure UMP messages for applicable regions. For a release build supply `-PliveAds=true` and `-PadAppId`, `-PadBannerId`, `-PadInterstitialId`, `-PadRewardId`, `-PadNativeId` with the actual IDs. The build rejects Google's demo IDs in live mode. Debug builds retain demo IDs. Review placement policies and verify premium suppression with a licensed tester before enabling live ads.

Use GitHub Actions secrets for upload signing only. Do not commit keys or passwords. The AdMob app ID and unit IDs are public identifiers. Do not pass document names or contents to ad requests.

The trusted-main signing job reads repository variables LIVE_ADS, ADMOB_APP_ID, ADMOB_BANNER_ID, ADMOB_INTERSTITIAL_ID, ADMOB_REWARD_ID, ADMOB_NATIVE_ID, LIFETIME_PRODUCT_ID, SUBSCRIPTION_PRODUCT_ID and SUBSCRIPTION_BASE_PLAN. Set LIVE_ADS to true only after consent and placement review. Unset variables leave monetization disabled. Signing secrets remain separate.

