package com.example.showphotoapp.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.showphotoapp.data.AppSettings
import com.example.showphotoapp.data.MediaCacheDatabase
import com.example.showphotoapp.data.MediaEntry
import com.example.showphotoapp.data.MediaScanner
import com.example.showphotoapp.data.MediaType
import com.example.showphotoapp.data.SettingsRepository
import com.example.showphotoapp.domain.SlideshowLogic
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class PhotoFrameUiState(
    val settings: AppSettings = AppSettings(),
    val queue: List<MediaEntry> = emptyList(),
    val currentIndex: Int = 0,
    val now: LocalDateTime = LocalDateTime.now(),
    val isSleeping: Boolean = false,
    val isScanning: Boolean = false,
    val statusMessage: String? = null,
    val warnings: List<String> = emptyList()
) {
    val currentItem: MediaEntry?
        get() = queue.getOrNull(currentIndex)

    val hasFolder: Boolean
        get() = settings.folderUri != null
}

class PhotoFrameViewModel(
    application: Application,
    private val settingsRepository: SettingsRepository,
    private val database: MediaCacheDatabase,
    private val scanner: MediaScanner
) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(PhotoFrameUiState())
    val uiState: StateFlow<PhotoFrameUiState> = _uiState

    private var advanceJob: Job? = null
    private var sleepOverrideUntil: LocalDateTime? = null

    init {
        val settings = settingsRepository.load()
        val media = database.getVisibleMedia()
        val queue = SlideshowLogic.buildQueue(
            media = media,
            today = LocalDate.now(),
            shuffle = settings.shuffle
        )
        _uiState.value = PhotoFrameUiState(
            settings = settings,
            queue = queue,
            isSleeping = shouldSleep(LocalDateTime.now(), settings),
            statusMessage = if (queue.isEmpty()) "请选择照片/视频文件夹并扫描" else null
        )
        startTicker()
        if (settings.folderUri != null && queue.isEmpty()) {
            scanFolder()
        }
    }

    fun setFolder(uri: Uri) {
        val newSettings = _uiState.value.settings.copy(folderUri = uri.toString())
        updateSettings(newSettings)
        scanFolder()
    }

    fun scanFolder() {
        val folderUri = _uiState.value.settings.folderUri ?: return
        if (_uiState.value.isScanning) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, statusMessage = "正在扫描媒体文件") }
            val result = runCatching {
                scanner.scan(Uri.parse(folderUri), database)
            }
            result.onSuccess { scanResult ->
                val media = database.getVisibleMedia()
                rebuildQueue(media = media, keepCurrentUri = _uiState.value.currentItem?.uriString)
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        warnings = scanResult.warnings.take(20),
                        statusMessage = "扫描完成：${scanResult.mediaCount} 个媒体文件"
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        statusMessage = "扫描失败：${error.message ?: error.javaClass.simpleName}"
                    )
                }
            }
        }
    }

    fun updateSettings(settings: AppSettings) {
        val cleaned = settings.copy(
            intervalSeconds = settings.intervalSeconds.coerceIn(5, 3600),
            dimOverlay = settings.dimOverlay.coerceIn(0f, 0.85f),
            videoMaxSeconds = settings.videoMaxSeconds.coerceIn(5, 3600)
        )
        settingsRepository.save(cleaned)
        _uiState.update {
            val queue = SlideshowLogic.buildQueue(
                media = database.getVisibleMedia(),
                today = LocalDate.now(),
                shuffle = cleaned.shuffle
            )
            it.copy(
                settings = cleaned,
                queue = queue,
                currentIndex = it.currentItem?.let { current ->
                    queue.indexOfFirst { item -> item.uriString == current.uriString }.takeIf { index -> index >= 0 }
                } ?: 0,
                isSleeping = shouldSleep(LocalDateTime.now(), cleaned)
            )
        }
    }

    fun registerUserInteraction() {
        val state = _uiState.value
        val now = LocalDateTime.now()
        if (SlideshowLogic.isSleeping(now.toLocalTime(), state.settings)) {
            sleepOverrideUntil = now.plusMinutes(1)
            _uiState.update { it.copy(now = now, isSleeping = false) }
        }
    }

    fun next() {
        moveBy(1)
    }

    fun previous() {
        moveBy(-1)
    }

    fun toggleFavorite() {
        val item = _uiState.value.currentItem ?: return
        database.setFavorite(item.uriString, !item.favorite)
        rebuildQueue(database.getVisibleMedia(), item.uriString)
    }

    fun hideCurrent() {
        val item = _uiState.value.currentItem ?: return
        database.setHidden(item.uriString, true)
        rebuildQueue(database.getVisibleMedia(), null)
    }

    private fun startTicker() {
        advanceJob?.cancel()
        advanceJob = viewModelScope.launch {
            var elapsed = 0
            while (true) {
                delay(1_000)
                val current = _uiState.value
                val now = LocalDateTime.now()
                val sleeping = shouldSleep(now, current.settings)
                _uiState.update { it.copy(now = now, isSleeping = sleeping) }

                if (sleeping || current.currentItem?.mediaType == MediaType.Video || current.queue.isEmpty()) {
                    elapsed = 0
                    continue
                }

                elapsed += 1
                if (elapsed >= current.settings.intervalSeconds) {
                    elapsed = 0
                    next()
                }
            }
        }
    }

    private fun shouldSleep(now: LocalDateTime, settings: AppSettings): Boolean {
        val scheduledSleep = SlideshowLogic.isSleeping(now.toLocalTime(), settings)
        if (!scheduledSleep) {
            sleepOverrideUntil = null
            return false
        }
        val overrideUntil = sleepOverrideUntil ?: return true
        if (now.isBefore(overrideUntil)) {
            return false
        }
        sleepOverrideUntil = null
        return true
    }

    private fun moveBy(delta: Int) {
        _uiState.update { state ->
            if (state.queue.isEmpty()) {
                state
            } else {
                val nextIndex = Math.floorMod(state.currentIndex + delta, state.queue.size)
                state.copy(currentIndex = nextIndex)
            }
        }
    }

    private fun rebuildQueue(media: List<MediaEntry>, keepCurrentUri: String?) {
        _uiState.update { state ->
            val queue = SlideshowLogic.buildQueue(
                media = media,
                today = LocalDate.now(),
                shuffle = state.settings.shuffle
            )
            val index = keepCurrentUri?.let { uri ->
                queue.indexOfFirst { it.uriString == uri }.takeIf { it >= 0 }
            } ?: 0
            state.copy(
                queue = queue,
                currentIndex = index.coerceAtMost((queue.size - 1).coerceAtLeast(0)),
                statusMessage = if (queue.isEmpty()) "未找到支持的照片或视频" else state.statusMessage
            )
        }
    }
}
