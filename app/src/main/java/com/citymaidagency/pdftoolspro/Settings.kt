package com.citymaidagency.pdftoolspro

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

@Composable
fun Settings(vm: Workspace, config: Config, ads: AdManager) {
    val context = LocalContext.current
    val link = "https://play.google.com/store/apps/details?id=" + context.packageName
    var article by remember { mutableIntStateOf(0) }
    val articles = mapOf(R.string.privacy to "privacy.txt", R.string.terms to "terms.txt",
        R.string.licenses to "licenses.txt")
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Heading(s(R.string.language))
        Languages(config.language, true) { vm.configure(config.copy(language = it)) }
        Heading(s(R.string.theme))
        Choices(listOf(R.string.system, R.string.light, R.string.dark), config.theme) {
            vm.configure(config.copy(theme = it))
        }
        Heading(s(R.string.quality))
        Choices(levels, config.quality) { vm.configure(config.copy(quality = it)) }
        Heading(s(R.string.compression))
        Choices(levels, config.compression) { vm.configure(config.copy(compression = it)) }
        var prefix by remember(config.prefix) { mutableStateOf(config.prefix) }
        Field(prefix, R.string.prefix) { prefix = it.take(55) }
        TextButton(onClick = {
            runCatching { vm.configure(config.copy(prefix = safeBase(prefix))) }
                .onSuccess { vm.message = R.string.done }.onFailure { vm.message = R.string.failed }
        }) { Text(s(R.string.save)) }
        HorizontalDivider()
        Heading(s(R.string.local))
        Text(s(R.string.local_desc))
        TextButton(onClick = { vm.clean(false) }) { Text(s(R.string.clear_cache)) }
        TextButton(onClick = { vm.clean(true) }) { Text(s(R.string.clear_history)) }
        HorizontalDivider()
        Heading(s(R.string.premium))
        if (ads.adultEligible || (BuildConfig.PREMIUM_ID.isBlank() && BuildConfig.SUBSCRIPTION_ID.isBlank())) {
        when {
            ads.premium -> Text(s(R.string.owned))
            BuildConfig.PREMIUM_ID.isBlank() -> Unit
            else -> Button(onClick = ads::buy, enabled = ads.product != null) {
                Text(s(R.string.remove_ads) + " " + ads.product?.oneTimePurchaseOfferDetails?.formattedPrice.orEmpty())
            }
        }
        if (!ads.lifetime && BuildConfig.SUBSCRIPTION_ID.isNotBlank()) {
            if (ads.subscribed) {
                Text(s(R.string.subscribed))
                TextButton(onClick = ads::manageSubscription) { Text(s(R.string.manage_subscription)) }
            } else {
                Button(onClick = ads::subscribe, enabled = ads.subscriptionToken != null) {
                    Text(s(R.string.subscribe) + " " + ads.subscriptionPrice)
                }
                Text(s(R.string.subscription_terms), style = MaterialTheme.typography.bodySmall)
            }
        }
        if (BuildConfig.PREMIUM_ID.isBlank() && BuildConfig.SUBSCRIPTION_ID.isBlank()) Text(s(R.string.disabled))
        if (BuildConfig.PREMIUM_ID.isNotBlank() || BuildConfig.SUBSCRIPTION_ID.isNotBlank())
            TextButton(onClick = ads::restore) { Text(s(R.string.restore)) }
        }
        if (ads.adsConfigured && !ads.premium) {
            if (!ads.enabled) TextButton(onClick = ads::request) { Text(s(R.string.retry_consent)) }
            if (ads.enabled && ads.rewardReady) TextButton(onClick = ads::showReward) { Text(s(R.string.reward)) }
        }
        if (ads.privacyOptionsRequired) TextButton(onClick = ads::privacy) { Text(s(R.string.consent)) }
        if (ads.premium || ads.rewarded) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s(R.string.gold), Modifier.weight(1f))
            Switch(ads.gold, { ads.gold = it })
        }
        HorizontalDivider()
        Heading(s(R.string.app_name) + " � " + BuildConfig.VERSION_NAME)
        articles.keys.forEach { key -> TextButton(onClick = { article = key }) { Text(s(key)) } }
        TextButton(onClick = {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
                .onFailure { vm.message = R.string.failed }
        }) { Text(s(R.string.rate)) }
        TextButton(onClick = {
            runCatching {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, link)
                }, null))
            }.onFailure { vm.message = R.string.failed }
        }) { Text(s(R.string.app_share)) }
        NativePlacement(ads)
    }
    if (article != 0) {
        val asset = articles.getValue(article)
        val lang = LocalStrings.current.configuration.locales[0].language
        val body by produceState("", asset, lang) {
            value = withContext(Dispatchers.IO) {
                val paths = when {
                    asset == "licenses.txt" -> listOf(asset, "tessdata/LICENSE.txt", "apache-2.0.txt")
                    lang == "bn" || lang == "hi" -> listOf("$lang/$asset")
                    else -> listOf(asset)
                }
                paths.joinToString("\n\n") { path ->
                    context.assets.open(path).bufferedReader().use { it.readText() }
                }
            }
        }
        AlertDialog(onDismissRequest = { article = 0 }, title = { Text(s(article)) },
            text = { Text(body, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { article = 0 }) { Text(s(R.string.back)) } })
    }
}
