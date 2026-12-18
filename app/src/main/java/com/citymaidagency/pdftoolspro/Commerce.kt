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
private const val PRODUCT_TYPE = BillingClient.ProductType.INAPP

@Composable
fun rememberCommerce(vm: Workspace): AdManager {
    val activity = requireNotNull(androidx.activity.compose.LocalActivity.current)
    val manager = remember(activity) { AdManager(activity, vm) }
    DisposableEffect(manager) {
        manager.connect()
        onDispose { manager.close() }
    }
    return manager
}

class AdManager(private val activity: Activity, private val vm: Workspace) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val preferences = activity.getSharedPreferences("premium", 0)
    private val consent by lazy { UserMessagingPlatform.getConsentInformation(activity) }
    var premium by mutableStateOf(preferences.getBoolean("owned", false))
        private set
    var rewarded by mutableStateOf(false)
    var gold by mutableStateOf(false)
    var enabled by mutableStateOf(false)
    private var interstitial: InterstitialAd? = null
    private var reward: RewardedAd? = null
    var rewardReady by mutableStateOf(false)
    private var last = 0L
    private var lastCount = 0
    private var billing: BillingClient? = null
    var product by mutableStateOf<ProductDetails?>(null)
    private var disposed = false
    val allowed get() = BuildConfig.TEST_ADS && enabled && !premium && !vm.busy && !disposed &&
        !activity.isFinishing && !activity.isDestroyed && consent.canRequestAds()

    fun request() {
        if (!BuildConfig.TEST_ADS || premium || vm.busy) return
        consent.requestConsentInfoUpdate(activity, ConsentRequestParameters.Builder().build(), {
            if (!disposed) UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                if (consent.canRequestAds() && !disposed && !premium) {
                    MobileAds.initialize(activity.applicationContext) {
                        scope.launch { enabled = true; preload() }
                    }
                } else vm.message = R.string.failed
            }
        }, { vm.message = R.string.failed })
    }

    fun privacy() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            if (it != null) vm.message = R.string.failed
            if (!consent.canRequestAds()) enabled = false
        }
    }

    private fun preload() {
        if (!allowed) return
        InterstitialAd.load(activity, DEMO + "1033173712", AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { if (allowed) interstitial = ad }
            })
        if (!rewarded) RewardedAd.load(activity, DEMO + "5224354917", AdRequest.Builder().build(),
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
        if (BuildConfig.PREMIUM_ID.isEmpty()) return
        val client = BillingClient.newBuilder(activity)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .setListener { result, _ ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) restore()
            }.build()
        billing = client
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingServiceDisconnected() { product = null }
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK || disposed) return
                restore()
                val id = QueryProductDetailsParams.Product.newBuilder().setProductType(PRODUCT_TYPE)
                    .setProductId(BuildConfig.PREMIUM_ID).build()
                client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder()
                    .setProductList(listOf(id)).build()) { res, data ->
                    if (res.responseCode == 0) product = data.productDetailsList.firstOrNull()
                }
            }
        })
    }

    fun restore() {
        val client = billing ?: return
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(PRODUCT_TYPE).build()) { res, list ->
            if (res.responseCode != 0) vm.message = R.string.failed
            else {
                val purchase = list.firstOrNull { BuildConfig.PREMIUM_ID in it.products &&
                    it.purchaseState == Purchase.PurchaseState.PURCHASED }
                premium = purchase != null
                preferences.edit().putBoolean("owned", premium).apply()
                if (purchase != null && !purchase.isAcknowledged) client.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
                ) { if (it.responseCode != 0) vm.message = R.string.failed }
            }
        }
    }

    fun buy() {
        val details = product ?: return
        val item = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
        details.oneTimePurchaseOfferDetails?.offerToken?.let { item.setOfferToken(it) }
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(item.build())).build()
        if (billing?.launchBillingFlow(activity, params)?.responseCode != 0) vm.message = R.string.failed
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
                adUnitId = DEMO + "6300978111"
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
        AdLoader.Builder(context, DEMO + "2247696110").forNativeAd {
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
