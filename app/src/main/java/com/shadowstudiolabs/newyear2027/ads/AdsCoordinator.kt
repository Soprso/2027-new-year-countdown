package com.shadowstudiolabs.newyear2027.ads

import android.app.Activity
import com.shadowstudiolabs.newyear2027.ads.ConsentManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Runs the consent flow once per process, then initialises and preloads the
 * rewarded ad. The unlock sheet can call [retry] when ads were unavailable.
 */
class AdsCoordinator(
    private val consentManager: ConsentManager,
    private val rewardedAds: RewardedAdManager,
    private val scope: CoroutineScope
) {

    private var started = false
    private var starting = false

    fun start(activity: Activity) {
        if (started || starting) return
        starting = true
        scope.launch {
            try {
                val canRequestAds = consentManager.requestConsent(activity)
                if (canRequestAds) {
                    rewardedAds.initialize(activity.applicationContext)
                } else {
                    rewardedAds.markUnavailable("Advertising consent is required to load a rewarded ad.")
                }
                started = true
            } catch (error: Exception) {
                rewardedAds.markUnavailable("Ads could not be prepared. Please try again.")
                started = true
            } finally {
                starting = false
            }
        }
    }

    fun retry(activity: Activity) {
        started = false
        start(activity)
    }
}
