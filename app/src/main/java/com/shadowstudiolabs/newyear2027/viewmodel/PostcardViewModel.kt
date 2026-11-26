package com.shadowstudiolabs.newyear2027.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadowstudiolabs.newyear2027.core.utils.AssetImageLoader
import com.shadowstudiolabs.newyear2027.data.local.PostcardImageSaver
import com.shadowstudiolabs.newyear2027.data.local.SettingsDataStore
import com.shadowstudiolabs.newyear2027.data.model.Postcard
import com.shadowstudiolabs.newyear2027.data.repository.PostcardRepository
import com.shadowstudiolabs.newyear2027.domain.MessageValidator
import com.shadowstudiolabs.newyear2027.domain.PostcardAccess
import com.shadowstudiolabs.newyear2027.domain.PostcardColor
import com.shadowstudiolabs.newyear2027.domain.PostcardFont
import com.shadowstudiolabs.newyear2027.domain.PostcardRenderer
import com.shadowstudiolabs.newyear2027.domain.PostcardTextStyle
import com.shadowstudiolabs.newyear2027.domain.resolvePostcardColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.coroutineContext

sealed interface SaveState {
    data object Idle : SaveState
    data object Saving : SaveState
    data class Success(val displayName: String) : SaveState
    data object Error : SaveState
}

data class PostcardEditorState(
    val postcard: Postcard? = null,
    val accessChecked: Boolean = false,
    val isUnlocked: Boolean = false,
    val previewSource: Bitmap? = null,
    val preview: Bitmap? = null,
    val aspectRatio: Float = 0.75f,
    val message: String = "",
    val font: PostcardFont = PostcardFont.ELEGANT_SERIF,
    val color: PostcardColor = PostcardColor.WHITE,
    val customColorArgb: Int? = null,
    val isRendering: Boolean = false,
    val loadFailed: Boolean = false,
    val saveState: SaveState = SaveState.Idle
) {
    val messageLength: Int get() = MessageValidator.length(message)
    val resolvedColorArgb: Int get() = resolvePostcardColor(color, customColorArgb)
}

class PostcardViewModel(
    savedStateHandle: SavedStateHandle,
    private val postcardRepository: PostcardRepository,
    private val settingsDataStore: SettingsDataStore,
    private val renderer: PostcardRenderer,
    private val imageSaver: PostcardImageSaver,
    private val context: Context
) : ViewModel() {

    private val cardId: String = checkNotNull(savedStateHandle["postcardId"]) {
        "postcardId is required"
    }

    private val _state = MutableStateFlow(PostcardEditorState())
    val state: StateFlow<PostcardEditorState> = _state.asStateFlow()

    private var previewSource: Bitmap? = null
    private var previewJob: Job? = null
    private var saveJob: Job? = null
    private var loadedSourceForAccess: Boolean = false

    init {
        observeUnlocks()
        loadPostcard()
    }

    private fun observeUnlocks() {
        viewModelScope.launch {
            settingsDataStore.settings
                .map { it.unlockedCardIds }
                .distinctUntilChanged()
                .collect { unlockedIds ->
                    val postcard = _state.value.postcard
                    val accessible = postcard != null &&
                        PostcardAccess.isAccessible(postcard, unlockedIds)
                    _state.update { it.copy(isUnlocked = accessible) }
                    if (accessible && !loadedSourceForAccess) {
                        loadPreviewSource()
                    }
                }
        }
    }

    private fun loadPostcard() {
        viewModelScope.launch {
            val postcard = postcardRepository.getPostcard(cardId)
            if (postcard == null) {
                _state.update {
                    it.copy(postcard = null, accessChecked = true, loadFailed = true)
                }
                return@launch
            }
            val unlockedIds = runCatching {
                settingsDataStore.settings.first().unlockedCardIds
            }.getOrDefault(emptySet())
            val accessible = PostcardAccess.isAccessible(postcard, unlockedIds)
            _state.update {
                it.copy(
                    postcard = postcard,
                    accessChecked = true,
                    isUnlocked = accessible
                )
            }
            if (accessible) loadPreviewSource()
        }
    }

    private suspend fun loadPreviewSource() {
        if (previewSource != null) return
        val postcard = _state.value.postcard ?: return
        loadedSourceForAccess = true
        val bitmap = AssetImageLoader.loadForEditing(context, postcard.assetPath)
        if (bitmap == null) {
            loadedSourceForAccess = false
            _state.update { it.copy(loadFailed = true) }
            return
        }
        previewSource = bitmap
        _state.update {
            it.copy(
                previewSource = bitmap,
                preview = bitmap,
                aspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat(),
                loadFailed = false
            )
        }
    }

    fun setMessage(value: String) {
        val normalized = MessageValidator.normalize(value)
        _state.update { it.copy(message = normalized) }
        schedulePreview()
    }

    fun setFont(font: PostcardFont) {
        if (_state.value.font == font) return
        _state.update { it.copy(font = font) }
        schedulePreview()
    }

    fun setColor(color: PostcardColor) {
        _state.update {
            it.copy(
                color = color,
                customColorArgb = if (color == PostcardColor.CUSTOM) {
                    it.customColorArgb ?: 0xFFF6E7C6.toInt()
                } else {
                    it.customColorArgb
                }
            )
        }
        schedulePreview()
    }

    fun setCustomColor(argb: Int) {
        _state.update { it.copy(color = PostcardColor.CUSTOM, customColorArgb = argb) }
        schedulePreview()
    }

    private fun schedulePreview() {
        if (previewSource == null) return
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            delay(PREVIEW_DEBOUNCE_MS)
            renderPreview()
        }
    }

    private suspend fun renderPreview() {
        val source = previewSource ?: return
        val snapshot = _state.value
        if (snapshot.message.isBlank()) {
            _state.update { it.copy(preview = source, isRendering = false) }
            return
        }
        _state.update { it.copy(isRendering = true) }
        val style = PostcardTextStyle(snapshot.font, snapshot.resolvedColorArgb)
        val rendered = withContext(Dispatchers.Default) {
            runCatching { renderer.render(source, snapshot.message, style) }.getOrNull()
        }
        coroutineContext.ensureActive()
        _state.update {
            it.copy(
                preview = rendered ?: it.preview,
                isRendering = false
            )
        }
    }

    fun download() {
        if (saveJob?.isActive == true) return
        val current = _state.value
        if (!current.isUnlocked || current.postcard == null) return
        if (current.isRendering) return

        saveJob = viewModelScope.launch {
            _state.update { it.copy(saveState = SaveState.Saving) }
            val snapshot = _state.value
            val postcard = snapshot.postcard ?: return@launch
            try {
                if (snapshot.message.isBlank()) {
                    val saved = imageSaver.save(
                        cardId = postcard.id,
                        personalized = false,
                        bitmap = null,
                        assetPath = postcard.assetPath
                    )
                    _state.update { it.copy(saveState = SaveState.Success(saved.displayName)) }
                } else {
                    val full = AssetImageLoader.loadFull(context, postcard.assetPath)
                        ?: throw IOException("Unable to decode postcard")
                    try {
                        val style = PostcardTextStyle(snapshot.font, snapshot.resolvedColorArgb)
                        val rendered = withContext(Dispatchers.Default) {
                            renderer.render(full, snapshot.message, style)
                        }
                        try {
                            val saved = imageSaver.save(
                                cardId = postcard.id,
                                personalized = true,
                                bitmap = rendered,
                                assetPath = postcard.assetPath
                            )
                            _state.update {
                                it.copy(saveState = SaveState.Success(saved.displayName))
                            }
                        } finally {
                            rendered.recycle()
                        }
                    } finally {
                        full.recycle()
                    }
                }
            } catch (_: Throwable) {
                _state.update { it.copy(saveState = SaveState.Error) }
            }
        }
    }

    fun consumeSaveState() {
        _state.update { it.copy(saveState = SaveState.Idle) }
    }

    fun retryLoad() {
        loadedSourceForAccess = false
        loadPostcard()
    }

    override fun onCleared() {
        previewJob?.cancel()
        saveJob?.cancel()
        previewSource = null
        super.onCleared()
    }

    private companion object {
        const val PREVIEW_DEBOUNCE_MS = 90L
    }
}
