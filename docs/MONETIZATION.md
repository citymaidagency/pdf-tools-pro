# Monetization configuration

## AdMob

The publisher's Android app and four ad unit IDs are configured in `gradle.properties`. These are public identifiers. Debug builds always use Google sample IDs, and ads are off unless built with `-PtestAds=true`. Core document operations never require an ad or purchase.

Release ads are opt-in with `-PliveAds=true`. On trusted main, set the GitHub repository variable `LIVE_ADS` to `true` after completing the following steps. Unset or false leaves live ads off. The signing job reads the committed IDs. Override them locally with `-PadAppId`, `-PadBannerId`, `-PadInterstitialId`, `-PadRewardId` and `-PadNativeId` when needed.

1. In AdMob confirm the app package is `com.citymaidagency.pdftoolspro` and each unit matches its format. Link the Play listing when available.
2. Publish applicable messages in **Privacy & messaging** for this AdMob app. Review regional requirements, audience and consent settings. A pending AdMob app review may delay serving.
3. Verify UMP on a registered test device in applicable regions. The app checks consent before loading ads and shows privacy choices when required. Verify refusal, revocation, offline startup and premium suppression.
4. Review placement with [AdMob policies](https://support.google.com/admob/answer/6066980). Banner is on Home, native is in Settings, interstitial is eligible after four completed operations with a four-minute interval, and optional rewarded ads change session colors. No ads are shown during processing.

## Play Billing

In Play Console create a subscription and an active base plan. Optionally create a non-consumable one-time product for lifetime access. Set repository variables `SUBSCRIPTION_PRODUCT_ID`, `SUBSCRIPTION_BASE_PLAN` and, if used, `LIFETIME_PRODUCT_ID`. Leave them unset until the actual products exist. The app selects the base plan without an introductory offer and displays Play's localized price.

Upload a signed AAB to an internal test track and install through Play using a license tester. Verify purchase, pending state, acknowledgement, restore, renewal, cancellation, expiry and refund. Subscription access can be cached for up to 72 hours after a successful Play query. Local entitlement checks are vulnerable to tampering and cannot detect revocation in real time. Stronger verification requires a trusted service using the Play Developer API.

## Signing

The trusted-main workflow requires `UPLOAD_STORE_BASE64`, `UPLOAD_STORE_PASSWORD`, `UPLOAD_KEY_ALIAS` and `UPLOAD_KEY_PASSWORD` as GitHub Actions secrets. Never commit an upload key or passwords. Without the store secret the signed bundle step is skipped. See [the release checklist](PLAY_RELEASE_CHECKLIST.md).
