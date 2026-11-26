package com.shadowstudiolabs.newyear2027.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadowstudiolabs.newyear2027.audio.BackgroundMusicManager
import com.shadowstudiolabs.newyear2027.data.local.SettingsDataStore
import com.shadowstudiolabs.newyear2027.data.model.AppSettings
import com.shadowstudiolabs.newyear2027.data.model.Postcard
import com.shadowstudiolabs.newyear2027.data.repository.PostcardRepository
import com.shadowstudiolabs.newyear2027.domain.CountdownCalculator
import com.shadowstudiolabs.newyear2027.domain.CountdownState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HomeViewModel(
    private val countdownCalculator: CountdownCalculator,
    private val postcardRepository: PostcardRepository,
    private val settingsDataStore: SettingsDataStore,
    private val musicManager: BackgroundMusicManager
) : ViewModel() {

    private val _countdown = MutableStateFlow(countdownCalculator.calculate())
    val countdown: StateFlow<CountdownState> = _countdown.asStateFlow()

    private val _postcards = MutableStateFlow<List<Postcard>>(emptyList())
    val postcards: StateFlow<List<Postcard>> = _postcards.asStateFlow()

    private val _loadingPostcards = MutableStateFlow(true)
    val loadingPostcards: StateFlow<Boolean> = _loadingPostcards.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsDataStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val unlockedCardIds: StateFlow<Set<String>> = settings
        .map { it.unlockedCardIds }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val musicEnabled: StateFlow<Boolean> = settings
        .map { it.musicEnabled }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private var tickJob: Job? = null

    init {
        musicManager.onHomeActive()
        refreshCountdown()
        loadPostcards()
    }

    fun loadPostcards() {
        viewModelScope.launch {
            _loadingPostcards.value = true
            _postcards.value = postcardRepository.getPostcards()
            _loadingPostcards.value = false
        }
    }

    fun startTicking() {
        if (tickJob?.isActive == true) return
        tickJob = viewModelScope.launch {
            while (isActive) {
                refreshCountdown()
                delay(millisToNextSecond())
            }
        }
    }

    fun stopTicking() {
        tickJob?.cancel()
        tickJob = null
    }

    fun refreshCountdown() {
        _countdown.value = countdownCalculator.calculate()
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setMusicEnabled(enabled) }
    }

    fun toggleMusic() {
        setMusicEnabled(!musicEnabled.value)
    }

    fun unlockPostcard(cardId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = runCatching { settingsDataStore.unlockCard(cardId) }.isSuccess
            onResult(success)
        }
    }

    private fun millisToNextSecond(): Long =
        (1_000L - (System.currentTimeMillis() % 1_000L)).coerceIn(25L, 1_000L)

    override fun onCleared() {
        stopTicking()
        super.onCleared()
    }
}
