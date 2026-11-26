package com.shadowstudiolabs.newyear2027.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.shadowstudiolabs.newyear2027.BuildConfig
import com.shadowstudiolabs.newyear2027.domain.RewardEvent
import com.shadowstudiolabs.newyear2027.domain.RewardGrantPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface RewardedAdStatus {
    data object Idle : RewardedAdStatus
    data object Loading : RewardedAdStatus
    data object Ready : RewardedAdStatus
    data object Showing : RewardedAdStatus
    data class Error(val message: String) : RewardedAdStatus
}

/**
 * Loads and shows a single rewarded ad. An unlock is granted only from Google's
 * OnUserEarnedRewardListener, routed through [RewardGrantPolicy]. Opening or
 * dismissing the ad can never unlock a card.
 */
class RewardedAdManager {

    private val _status = MutableStateFlow<RewardedAdStatus>(RewardedAdStatus.Idle)
    val status: StateFlow<RewardedAdStatus> = _status.asStateFlow()

    private var rewardedAd: RewardedAd? = null
    private var initialized = false
    private var initializing = false
    private var loading = false

    fun initialize(context: Context) {
        if (initialized || initializing) {
            return
        }
        initializing = true
        _status.value = RewardedAdStatus.Loading
        MobileAds.initialize(context) {
            initializing = false
            initialized = true
            preload(context)
        }
    }

    fun preload(context: Context) {
        if (!initialized) return
        if (loading || rewardedAd != null) return
        if (_status.value is RewardedAdStatus.Showing) return

        loading = true
        _status.value = RewardedAdStatus.Loading
        RewardedAd.load(
            context,
            BuildConfig.REWARDED_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loading = false
                    rewardedAd = ad
                    _status.value = RewardedAdStatus.Ready
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loading = false
                    rewardedAd = null
                    Log.w(TAG, "Rewarded ad failed to load: ${error.message}")
                    _status.value = RewardedAdStatus.Error(error.message)
                }
            }
        )
    }

    /**
     * @return true when an ad was available and is being shown.
     */
    fun show(
        activity: Activity,
        requestedCardId: String,
        onGranted: (cardId: String) -> Unit
    ): Boolean {
        val ad = rewardedAd ?: return false
        rewardedAd = null
        _status.value = RewardedAdStatus.Showing
        var rewardDelivered = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                // Keep the manager in Showing until dismissal/failure. This
                // callback records the display lifecycle without granting.
                _status.value = RewardedAdStatus.Showing
            }

            override fun onAdDismissedFullScreenContent() {
                _status.value = RewardedAdStatus.Loading
                preload(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                _status.value = RewardedAdStatus.Error(error.message)
            }
        }

        ad.show(activity) { rewardItem ->
            if (rewardDelivered) return@show
            rewardDelivered = true
            val granted = RewardGrantPolicy.grantedCardId(
                event = RewardEvent.Earned(rewardItem.amount, rewardItem.type),
                requestedCardId = requestedCardId
            )
            if (granted != null) onGranted(granted)
        }
        return true
    }

    fun markUnavailable(message: String) {
        loading = false
        rewardedAd = null
        _status.value = RewardedAdStatus.Error(message)
    }

    fun retry(context: Context) {
        loading = false
        preload(context)
    }

    private companion object {
        const val TAG = "RewardedAdManager"
    }
}
