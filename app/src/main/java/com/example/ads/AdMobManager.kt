package com.example.ads

import android.app.Activity
import android.content.Context
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Policy-compliant Google Mobile Ads + UMP consent manager.
 * - Uses BuildConfig IDs (defaulting to official Google Test Ad Unit IDs).
 * - Never auto-clicks, never shows interstitials during active detection,
 *   and degrades gracefully if Play Services / WebView / network are unavailable.
 */
object AdMobConfig {
    private const val TEST_BANNER = "ca-app-pub-3940256099942544/6300978111"
    private const val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    private const val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"

    val bannerAdUnitId: String
        get() = BuildConfig.ADMOB_BANNER_ID.takeIf { it.isNotBlank() } ?: TEST_BANNER

    val interstitialAdUnitId: String
        get() = BuildConfig.ADMOB_INTERSTITIAL_ID.takeIf { it.isNotBlank() } ?: TEST_INTERSTITIAL

    val rewardedAdUnitId: String
        get() = BuildConfig.ADMOB_REWARDED_ID.takeIf { it.isNotBlank() } ?: TEST_REWARDED
}

class AdMobManager(private val context: Context) {

    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private var isInitialized = false
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var lastInterstitialShownMs = 0L

    fun isAdsRuntimeSupported(context: Context): Boolean {
        return try {
            val gmsResult = com.google.android.gms.common.GoogleApiAvailability
                .getInstance()
                .isGooglePlayServicesAvailable(context)
            if (gmsResult != com.google.android.gms.common.ConnectionResult.SUCCESS) {
                return false
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                android.webkit.WebView.getCurrentWebViewPackage() != null
            } else {
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun initializeWithConsent(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (!isAdsRuntimeSupported(activity)) return
        try {
            val params = ConsentRequestParameters.Builder().build()
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                {
                    if (activity.isFinishing || activity.isDestroyed) return@requestConsentInfoUpdate
                    try {
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                            try {
                                _privacyOptionsRequired.value =
                                    consentInfo.privacyOptionsRequirementStatus ==
                                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                                if (consentInfo.canRequestAds()) {
                                    _canRequestAds.value = true
                                    initializeMobileAds(activity)
                                }
                            } catch (_: Throwable) {
                            }
                        }
                    } catch (_: Throwable) {
                    }
                },
                {
                    try {
                        if (consentInfo.canRequestAds()) {
                            _canRequestAds.value = true
                            initializeMobileAds(activity)
                        }
                    } catch (_: Throwable) {
                    }
                }
            )
            if (consentInfo.canRequestAds()) {
                _canRequestAds.value = true
                initializeMobileAds(activity)
            }
        } catch (_: Throwable) {
            // Safe fallback in test / emulator / offline environments
        }
    }

    fun showPrivacyOptionsForm(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ -> }
        } catch (_: Throwable) {
        }
    }

    private fun initializeMobileAds(context: Context) {
        if (isInitialized) return
        isInitialized = true
        try {
            MobileAds.initialize(context.applicationContext) {
                try {
                    loadInterstitial()
                    loadRewarded()
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun loadInterstitial() {
        if (!_canRequestAds.value) return
        try {
            InterstitialAd.load(
                context,
                AdMobConfig.interstitialAdUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                    }
                }
            )
        } catch (_: Throwable) {
        }
    }

    fun maybeShowInterstitial(activity: Activity, isDetectingActive: Boolean) {
        if (isDetectingActive || !_canRequestAds.value) return
        if (activity.isFinishing || activity.isDestroyed) return
        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownMs < 120_000L) return
        val ad = interstitialAd ?: return
        lastInterstitialShownMs = now
        try {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    interstitialAd = null
                    loadInterstitial()
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    interstitialAd = null
                }
            }
            ad.show(activity)
        } catch (_: Throwable) {
            interstitialAd = null
        }
    }

    fun loadRewarded() {
        if (!_canRequestAds.value) return
        try {
            RewardedAd.load(
                context,
                AdMobConfig.rewardedAdUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                    }
                }
            )
        } catch (_: Throwable) {
        }
    }

    fun showRewarded(activity: Activity, onRewardEarned: () -> Unit, onUnavailable: () -> Unit) {
        val ad = rewardedAd
        if (ad == null || !_canRequestAds.value || activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            loadRewarded()
            return
        }
        try {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    rewardedAd = null
                    loadRewarded()
                }
            }
            ad.show(activity) {
                onRewardEarned()
            }
        } catch (_: Throwable) {
            onUnavailable()
        }
    }
}
