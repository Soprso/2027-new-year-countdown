package com.shadowstudiolabs.newyear2027

import android.app.Application
import android.content.ComponentCallbacks2
import com.shadowstudiolabs.newyear2027.core.utils.AssetImageLoader

class NewYearApplication : Application(), ComponentCallbacks2 {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            AssetImageLoader.trimMemory()
        }
    }
}
