package com.citymaidagency.pdftoolspro

import android.app.Activity
import android.os.SystemClock
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.android.billingclient.api.*
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.*
import com.google.android.gms.ads.nativead.*
import com.google.android.gms.ads.rewarded.*
import com.google.android.ump.*
import kotlinx.coroutines.*

private const val DEMO = "ca-app-pub-3940256099942544/"

@Composable
fun rememberCommerce(vm: Workspace): AdManager {
    val activity = requireNotNull(androidx.activity.compose.LocalActivity.current)
    val manager = remember(activity) { AdManager(activity, vm) }
    DisposableEffect(manager) {
        onDispose { manager.close() }
    }
    LaunchedEffect(manager, manager.adultEligible) {
        if (manager.adultEligible) manager.connect()
    }
    LaunchedEffect(manager, manager.premium, manager.adultEligible) {
        if (manager.adsConfigured) manager.request()
    }
    return manager
}

class AdManager(private val activity: Activity, private val vm: Workspace) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val preferences = activity.getSharedPreferences("premium", 0)
    private val consent by lazy { UserMessagingPlatform.getConsentInformation(activity) }
    private fun cachedSubscription() = Entitlements.subscriptionCached(
        preferences.getBoolean("subscribed", false), preferences.getLong("subscriptionVerifiedAt", 0),
        System.currentTimeMillis())
    var premium by mutableStateOf(preferences.getBoolean("lifetime", preferences.getBoolean("owned", false)) || cachedSubscription())
        private set
    var lifetime by mutableStateOf(preferences.getBoolean("lifetime", preferences.getBoolean("owned", false)))
        private set
    var subscribed by mutableStateOf(cachedSubscription())
        private set
    var subscription by mutableStateOf<ProductDetails?>(null)
        private set
    var subscriptionToken by mutableStateOf<String?>(null)
        private set
    var subscriptionPrice by mutableStateOf("")
        private set
    var billingReady by mutableStateOf(false)
        private set
    var rewarded by mutableStateOf(false)
    var gold by mutableStateOf(false)
    var enabled by mutableStateOf(false)
    var privacyOptionsRequired by mutableStateOf(false)
        private set
    private var requesting = false
    private var interstitial: InterstitialAd? = null
    private var reward: RewardedAd? = null
    var rewardReady by mutableStateOf(false)
    private var last = 0L
    private var lastCount = 0
    private var billing: BillingClient? = null
    var product by mutableStateOf<ProductDetails?>(null)
    private var disposed = false
    private val agePreferences = activity.getSharedPreferences("age_choice", 0)
    var ageChosen by mutableStateOf(agePreferences.contains("adult"))
        private set
    var adultEligible by mutableStateOf(agePreferences.getBoolean("adult", false))
        private set
    val needsAgeScreen get() = !ageChosen && (BuildConfig.LIVE_ADS || BuildConfig.TEST_ADS ||
        BuildConfig.PREMIUM_ID.isNotBlank() || BuildConfig.SUBSCRIPTION_ID.isNotBlank())
    fun chooseAge(age: Int?) {
        require(age == null || age in 0..120)
        val adult = age != null && age >= 18
        agePreferences.edit().putBoolean("adult", adult).apply()
        adultEligible = adult
        ageChosen = true
    }
    val adsConfigured get() = adultEligible && (BuildConfig.LIVE_ADS || BuildConfig.TEST_ADS)
    val allowed get() = adsConfigured && enabled && !premium && !vm.busy && !disposed &&
        !activity.isFinishing && !activity.isDestroyed && consent.canRequestAds()

    fun request() {
        if (!adsConfigured || requesting || enabled || disposed) return
        requesting = true
        consent.requestConsentInfoUpdate(activity, ConsentRequestParameters.Builder().build(), {
            privacyOptionsRequired = consent.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
            if (premium) {
                requesting = false
                return@requestConsentInfoUpdate
            }
            if (!disposed) UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                requesting = false
                if (error != null) vm.message = R.string.failed
                initializeIfAllowed()
            }
            else requesting = false
        }, {
            requesting = false
            // UMP can retain a valid consent decision from a previous session.
            privacyOptionsRequired = consent.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
            initializeIfAllowed()
        })
    }

    private fun initializeIfAllowed() {
        if (!consent.canRequestAds() || disposed || premium || enabled) return
        MobileAds.initialize(activity.applicationContext) {
            scope.launch {
                if (!disposed && !premium && consent.canRequestAds()) {
                    enabled = true
                    preload()
                }
            }
        }
    }

    fun privacy() {
        if (!privacyOptionsRequired || disposed) return
        enabled = false
        interstitial = null
        reward = null
        rewardReady = false
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            if (it != null) vm.message = R.string.failed
            initializeIfAllowed()
        }
    }

    private fun preload() {
        if (!allowed) return
        InterstitialAd.load(activity, if (BuildConfig.LIVE_ADS) BuildConfig.INTERSTITIAL_ID else DEMO + "1033173712", AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { if (allowed) interstitial = ad }
            })
        if (!rewarded) RewardedAd.load(activity, if (BuildConfig.LIVE_ADS) BuildConfig.REWARD_ID else DEMO + "5224354917", AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    if (allowed) { reward = ad; rewardReady = true }
                }
            })
    }

    fun transition(count: Int) {
        val now = SystemClock.elapsedRealtime()
        if (!allowed || count - lastCount < 4 || (last != 0L && now - last < 240000)) return
        val ad = interstitial ?: return
        last = now
        lastCount = count
        interstitial = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = preload()
        }
        ad.show(activity)
    }

    fun showReward() {
        if (!allowed) return
        reward?.show(activity) { rewarded = true; gold = true }
        reward = null
        rewardReady = false
    }

    fun connect() {
        if (!adultEligible || billing != null || disposed) return
        if (BuildConfig.PREMIUM_ID.isEmpty() && BuildConfig.SUBSCRIPTION_ID.isEmpty()) return
        val client = BillingClient.newBuilder(activity)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().enablePrepaidPlans().build())
            .enableAutoServiceReconnection()
            .setListener { result, _ ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) restore()
                else if (result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED) vm.message = R.string.failed
            }.build()
        billing = client
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingServiceDisconnected() { product = null; subscription = null; billingReady = false }
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK || disposed) return
                billingReady = true
                restore()
                fun query(id: String, type: String) {
                    if (id.isEmpty()) return
                    val item = QueryProductDetailsParams.Product.newBuilder().setProductType(type)
                        .setProductId(id).build()
                    client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder()
                        .setProductList(listOf(item)).build()) { res, data ->
                        if (res.responseCode == 0 && !disposed) {
                            val details = data.productDetailsList.firstOrNull { it.productId == id }
                            if (type == BillingClient.ProductType.INAPP) product = details
                            else {
                                subscription = details
                                val offer = details?.subscriptionOfferDetails?.firstOrNull {
                                    it.basePlanId == BuildConfig.BASE_PLAN && it.offerId == null
                                }
                                subscriptionToken = offer?.offerToken
                                subscriptionPrice = offer?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice.orEmpty()
                            }
                        }
                    }
                }
                query(BuildConfig.PREMIUM_ID, BillingClient.ProductType.INAPP)
                query(BuildConfig.SUBSCRIPTION_ID, BillingClient.ProductType.SUBS)
            }
        })
    }

    fun restore() {
        val client = billing ?: return
        fun query(type: String, id: String, key: String) {
          if (id.isEmpty()) return
          client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(type).build()) { res, list ->
            if (res.responseCode != 0) vm.message = R.string.failed
            else {
                val purchase = list.firstOrNull { id in it.products &&
                    it.purchaseState == Purchase.PurchaseState.PURCHASED }
                val edit = preferences.edit().putBoolean(key, purchase != null)
                if (key == "subscribed") edit.putLong("subscriptionVerifiedAt", System.currentTimeMillis())
                edit.apply()
                lifetime = preferences.getBoolean("lifetime", preferences.getBoolean("owned", false))
                subscribed = cachedSubscription()
                premium = lifetime || subscribed
                if (purchase != null && !purchase.isAcknowledged) client.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
                ) { if (it.responseCode != 0) vm.message = R.string.failed }
            }
          }
        }
        query(BillingClient.ProductType.INAPP, BuildConfig.PREMIUM_ID, "lifetime")
        query(BillingClient.ProductType.SUBS, BuildConfig.SUBSCRIPTION_ID, "subscribed")
    }

    fun buy() {
        val details = product ?: return
        val item = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
        details.oneTimePurchaseOfferDetails?.offerToken?.let { item.setOfferToken(it) }
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(item.build())).build()
        if (billing?.launchBillingFlow(activity, params)?.responseCode != 0) vm.message = R.string.failed
    }

    fun subscribe() {
        val details = subscription ?: return
        val token = subscriptionToken ?: return
        val item = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
            .setOfferToken(token).build()
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(item)).build()
        if (billing?.launchBillingFlow(activity, params)?.responseCode != 0) vm.message = R.string.failed
    }

    fun manageSubscription() {
        val uri = android.net.Uri.parse("https://play.google.com/store/account/subscriptions").buildUpon()
            .appendQueryParameter("sku", BuildConfig.SUBSCRIPTION_ID)
            .appendQueryParameter("package", activity.packageName).build()
        runCatching { activity.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri)) }
            .onFailure { vm.message = R.string.failed }
    }

    fun close() {
        disposed = true
        scope.cancel()
        billing?.endConnection()
        reward = null
        interstitial = null
    }
}

@Composable
fun Banner(ads: AdManager) {
    if (!ads.allowed) return
    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
        AndroidView(factory = { ctx ->
            AdView(ctx).apply {
                adUnitId = if (BuildConfig.LIVE_ADS) BuildConfig.BANNER_ID else DEMO + "6300978111"
                setAdSize(AdSize.BANNER)
                loadAd(AdRequest.Builder().build())
            }
        }, onReset = null, onRelease = { it.destroy() })
    }
}

@Composable
fun NativePlacement(ads: AdManager) {
    if (!ads.allowed) return
    val context = LocalContext.current
    val label = s(R.string.ad)
    var loaded by remember { mutableStateOf<NativeAd?>(null) }
    DisposableEffect(ads) {
        var closed = false
        AdLoader.Builder(context, if (BuildConfig.LIVE_ADS) BuildConfig.NATIVE_ID else DEMO + "2247696110").forNativeAd {
            if (closed || !ads.allowed) it.destroy() else loaded = it
        }.build().loadAd(AdRequest.Builder().build())
        onDispose { closed = true; loaded?.destroy() }
    }
    loaded?.let { ad ->
        AndroidView(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), factory = { ctx ->
            NativeAdView(ctx).apply {
                val column = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
                column.addView(TextView(ctx).apply { text = label })
                val title = TextView(ctx).apply { text = ad.headline }
                column.addView(title)
                val media = MediaView(ctx)
                column.addView(media, ViewGroup.LayoutParams.MATCH_PARENT, (190 * resources.displayMetrics.density).toInt())
                val action = android.widget.Button(ctx).apply { text = ad.callToAction }
                column.addView(action)
                addView(column)
                headlineView = title
                mediaView = media
                callToActionView = action
                setNativeAd(ad)
            }
        }, onReset = null, onRelease = { it.destroy() })
    }
}
