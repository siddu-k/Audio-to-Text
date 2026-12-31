package com.animide.audiototext.ui.components

import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.animide.audiototext.AudioToTextApp
import com.animide.audiototext.BuildConfig
import com.animide.audiototext.ui.theme.NeoTheme
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * Small Neo-Brutalist Anchored Adaptive Banner AdMob Card placed on Home & Projects.
 * Follows Google Mobile Ads SDK guidelines: respects UMP consent, manages AdView lifecycle
 * (pause/resume/destroy), and collapses cleanly when offline or if an ad fails to load.
 */
@Composable
fun NeoAdMobBannerCard(
    modifier: Modifier = Modifier,
    isProUnlocked: Boolean = false,
) {
    if (isProUnlocked) return

    val context = LocalContext.current
    val app = context.applicationContext as? AudioToTextApp
    val canRequestAds by (app?.canRequestAds?.collectAsState() ?: remember { mutableStateOf(true) })
    if (!canRequestAds) return

    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = NeoTheme.colors
    var adFailed by remember { mutableStateOf(false) }

    if (adFailed) return

    val adWidthDp = (configuration.screenWidthDp - 44).coerceAtLeast(300)
    val adView = remember(context, adWidthDp) {
        createBannerAdView(
            context = context,
            adWidthDp = adWidthDp,
            onFailed = { adFailed = true },
        )
    }

    DisposableEffect(lifecycleOwner, adView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> adView.resume()
                Lifecycle.Event.ON_PAUSE -> adView.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView.destroy()
        }
    }

    NeoCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = colors.surface,
        cornerRadius = 14.dp,
        shadowOffset = 3.5.dp,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
    ) {
        AndroidView(
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                    (adView.parent as? ViewGroup)?.removeView(adView)
                    addView(adView)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        )
    }
}

private fun createBannerAdView(
    context: Context,
    adWidthDp: Int,
    onFailed: () -> Unit,
): AdView {
    return AdView(context).apply {
        adUnitId = BuildConfig.ADMOB_BANNER_AD_UNIT_ID
        setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp))
        adListener = object : AdListener() {
            override fun onAdFailedToLoad(error: LoadAdError) {
                onFailed()
            }
        }
        try {
            loadAd(AdRequest.Builder().build())
        } catch (_: Throwable) {
            onFailed()
        }
    }
}
