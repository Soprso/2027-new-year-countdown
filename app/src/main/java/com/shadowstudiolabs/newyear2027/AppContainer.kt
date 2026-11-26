package com.shadowstudiolabs.newyear2027

import android.content.Context
import com.shadowstudiolabs.newyear2027.ads.AdsCoordinator
import com.shadowstudiolabs.newyear2027.ads.ConsentManager
import com.shadowstudiolabs.newyear2027.ads.RewardedAdManager
import com.shadowstudiolabs.newyear2027.audio.BackgroundMusicManager
import com.shadowstudiolabs.newyear2027.data.local.PostcardImageSaver
import com.shadowstudiolabs.newyear2027.data.local.SettingsDataStore
import com.shadowstudiolabs.newyear2027.data.repository.PostcardRepository
import com.shadowstudiolabs.newyear2027.domain.CountdownCalculator
import com.shadowstudiolabs.newyear2027.domain.PostcardRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Small, explicit dependency container. The app deliberately avoids a DI
 * framework: the graph is tiny, fully known at compile time, and manual wiring
 * keeps startup fast and the release APK small.
 */
class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settingsDataStore = SettingsDataStore(appContext)
    val postcardRepository = PostcardRepository(appContext)
    val countdownCalculator = CountdownCalculator()
    val postcardRenderer = PostcardRenderer(appContext)
    val imageSaver = PostcardImageSaver(appContext)

    val consentManager = ConsentManager(appContext)
    val rewardedAds = RewardedAdManager()
    val adsCoordinator = AdsCoordinator(consentManager, rewardedAds, appScope)

    val musicManager = BackgroundMusicManager(
        context = appContext,
        settingsDataStore = settingsDataStore,
        scope = appScope
    )
}
