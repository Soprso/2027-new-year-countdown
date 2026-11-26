package com.shadowstudiolabs.newyear2027

import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shadowstudiolabs.newyear2027.viewmodel.HomeViewModel
import com.shadowstudiolabs.newyear2027.viewmodel.PostcardViewModel
import com.shadowstudiolabs.newyear2027.viewmodel.SettingsViewModel

object AppViewModelFactories {

    fun home(container: AppContainer) = viewModelFactory {
        initializer {
            HomeViewModel(
                countdownCalculator = container.countdownCalculator,
                postcardRepository = container.postcardRepository,
                settingsDataStore = container.settingsDataStore,
                musicManager = container.musicManager
            )
        }
    }

    fun postcard(container: AppContainer) = viewModelFactory {
        initializer {
            PostcardViewModel(
                savedStateHandle = createSavedStateHandle(),
                postcardRepository = container.postcardRepository,
                settingsDataStore = container.settingsDataStore,
                renderer = container.postcardRenderer,
                imageSaver = container.imageSaver,
                context = container.appContext
            )
        }
    }

    fun settings(container: AppContainer) = viewModelFactory {
        initializer {
            SettingsViewModel(
                settingsDataStore = container.settingsDataStore,
                consentManager = container.consentManager
            )
        }
    }
}
