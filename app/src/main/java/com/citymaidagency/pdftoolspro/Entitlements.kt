package com.citymaidagency.pdftoolspro

/** Bound offline access to subscriptions until Play can confirm ownership again. */
object Entitlements {
    private const val OFFLINE_WINDOW = 72L * 60 * 60 * 1000
    fun subscriptionCached(owned: Boolean, verifiedAt: Long, now: Long): Boolean =
        owned && verifiedAt > 0 && now >= verifiedAt && now - verifiedAt <= OFFLINE_WINDOW
}
