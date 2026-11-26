package com.shadowstudiolabs.newyear2027.ads

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentForm
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
import com.shadowstudiolabs.newyear2027.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Google UMP consent. Ads are only initialised after [requestConsent] reports
 * that ads may be requested. The privacy options form is surfaced in Settings
 * when Google requires it.
 */
class ConsentManager(private val context: Context) {

    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private var consentRequestedThisSession = false
    private var canRequestAdsThisSession = false

    suspend fun requestConsent(activity: Activity): Boolean {
        if (consentRequestedThisSession) return canRequestAdsThisSession

        val canRequestAds = suspendCancellableCoroutine { continuation ->
            val parameters = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .apply {
                    // Debug builds can force the EEA form with the test device id
                    // below. It is never used in release.
                    if (BuildConfig.DEBUG) {
                        setConsentDebugSettings(
                            ConsentDebugSettings.Builder(context)
                                .setDebugGeography(
                                    ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA
                                )
                                .build()
                        )
                    }
                }
                .build()

            val information = UserMessagingPlatform.getConsentInformation(context)
            information.requestConsentInfoUpdate(
                activity,
                parameters,
                {
                    updatePrivacyOptions(information)
                    if (information.isConsentFormAvailable) {
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                            updatePrivacyOptions(information)
                            if (continuation.isActive) {
                                continuation.resume(information.canRequestAds())
                            }
                            if (error != null) {
                                // Consent gathering failed; canRequestAds() still
                                // reflects any previously stored decision.
                            }
                        }
                    } else if (continuation.isActive) {
                        continuation.resume(information.canRequestAds())
                    }
                },
                {
                    updatePrivacyOptions(information)
                    if (continuation.isActive) {
                        continuation.resume(information.canRequestAds())
                    }
                }
            )
        }

        consentRequestedThisSession = true
        canRequestAdsThisSession = canRequestAds
        return canRequestAds
    }

    fun showPrivacyOptions(activity: Activity, onResult: (Boolean) -> Unit) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error: FormError? ->
            onResult(error == null)
        }
    }

    private fun updatePrivacyOptions(information: ConsentInformation) {
        _privacyOptionsRequired.value =
            information.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }
}
