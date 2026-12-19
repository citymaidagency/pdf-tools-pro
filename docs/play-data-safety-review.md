# Play Data Safety review

Review the final signed bundle and actual Play configuration before submitting declarations.

- Documents, passwords, local history and the entered age remain on the device. User-initiated exports go to the chosen destination.
- Live ads may collect and share IP address / approximate location, app interactions, diagnostics and device identifiers for advertising, analytics and fraud prevention. Review the SDK version and UMP settings.
- ML Kit may collect device/app information, identifiers and performance metrics for diagnostics and usage analytics. The smart scanner can download components through Google Play services.
- Billing uses Google Play for purchases and subscriptions. Review purchase-history disclosure against the Play Billing implementation.
- Check encryption in transit and deletion answers against all SDK behavior. Local deletion does not delete data held by Google.
- Verify target age groups and Families requirements for the exact uploaded build. The optional age screen prevents app-initiated ads and billing for non-adults and users who skip it.
- Review the public privacy policy and legal declarations with the publisher before submission.

References:
- https://developers.google.com/admob/android/privacy/play-data-disclosure
- https://developers.google.com/ml-kit/android-data-disclosure
- https://support.google.com/googleplay/android-developer/answer/10787469
- https://support.google.com/googleplay/android-developer/answer/9893335
