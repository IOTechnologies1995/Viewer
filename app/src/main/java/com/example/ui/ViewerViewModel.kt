package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.VcrPreferences
import com.example.data.model.CounterDisplayMode
import com.example.data.model.CueMarkerEntity
import com.example.data.model.TapeEntity
import com.example.data.remote.YouTubeUrlParser
import com.example.data.repository.TapeRepository
import com.example.player.MainDestination
import com.example.player.PlayerEngineMode
import com.example.player.TransportMode
import com.example.player.VcrDeckUiState
import com.example.player.VcrPlayerCallbacks
import com.example.player.VcrWebViewController
import com.example.player.WheelMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ViewerViewModel(
    private val repository: TapeRepository,
    private val preferences: VcrPreferences
) : ViewModel(), VcrPlayerCallbacks {

    val webViewController = VcrWebViewController()

    private val _uiState = MutableStateFlow(VcrDeckUiState())
    val uiState: StateFlow<VcrDeckUiState> = _uiState.asStateFlow()

    private var shuttleJob: Job? = null
    private var jogFeedbackJob: Job? = null
    private var osdFlashJob: Job? = null
    private var lastSavedPositionSeconds: Double = -10.0

    init {
        viewModelScope.launch {
            preferences.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            repository.allTapes.collect { tapes ->
                _uiState.update { state ->
                    val updatedCurrent = state.currentTape?.let { cur ->
                        tapes.find { it.videoId == cur.videoId } ?: cur
                    }
                    state.copy(allTapes = tapes, currentTape = updatedCurrent)
                }
            }
        }
        viewModelScope.launch {
            _uiState
                .map { it.currentTape?.videoId }
                .distinctUntilChanged()
                .flatMapLatest { videoId ->
                    if (videoId == null) flowOf(emptyList()) else repository.observeCues(videoId)
                }
                .collect { cues ->
                    _uiState.update { it.copy(currentCues = cues) }
                }
        }
    }

    fun selectDestination(destination: MainDestination) {
        _uiState.update {
            it.copy(
                destination = destination,
                isFullscreenMonitor = false
            )
        }
    }

    fun handleIncomingShareText(text: String?) {
        val videoId = YouTubeUrlParser.extractVideoId(text)
        if (videoId != null) {
            insertTape(videoId = videoId, resumeFromSaved = false)
        } else if (!text.isNullOrBlank()) {
            openSearchInBrowser(text.trim())
        }
    }

    fun insertTape(
        videoId: String,
        fallbackTitle: String? = null,
        resumeFromSaved: Boolean = true
    ) {
        viewModelScope.launch {
            stopShuttleLoop()
            val tape = repository.getOrCreateTape(videoId, fallbackTitle = fallbackTitle)
            val startPos = if (resumeFromSaved && tape.lastPositionSeconds > 3.0) {
                tape.lastPositionSeconds
            } else {
                0.0
            }
            lastSavedPositionSeconds = startPos

            _uiState.update {
                it.copy(
                    destination = MainDestination.DECK,
                    currentTape = tape,
                    transportMode = TransportMode.BUFFERING,
                    currentTimeSeconds = startPos,
                    durationSeconds = tape.durationSeconds,
                    playbackSpeed = tape.playbackSpeed,
                    loopStartSeconds = tape.loopStartSeconds,
                    loopEndSeconds = tape.loopEndSeconds,
                    playerErrorMessage = null,
                    browserDetectedVideoId = null
                )
            }
            flashOsd("LOAD TAPE")
            webViewController.loadVideo(videoId, startPos)
            if (tape.playbackSpeed != 1.0f) {
                webViewController.setPlaybackRate(tape.playbackSpeed)
            }
        }
    }

    fun openSearchInBrowser(query: String) {
        val url = YouTubeUrlParser.buildMobileSearchUrl(query)
        _uiState.update {
            it.copy(
                destination = MainDestination.YOUTUBE,
                browserTargetUrlToLoad = url,
                showLoadLinkDialog = false
            )
        }
    }

    fun openVideoInTunerFallback(videoId: String) {
        val url = "https://m.youtube.com/watch?v=$videoId"
        webViewController.pause()
        _uiState.update {
            it.copy(
                destination = MainDestination.YOUTUBE,
                browserTargetUrlToLoad = url,
                transportMode = TransportMode.PAUSE
            )
        }
    }

    fun consumeBrowserTargetUrl() {
        _uiState.update { it.copy(browserTargetUrlToLoad = null) }
    }

    fun onBrowserUrlChanged(url: String, title: String?) {
        val detectedId = YouTubeUrlParser.extractVideoId(url)
        val currentLoadedId = _uiState.value.currentTape?.videoId
        val shouldAutoInsert = detectedId != null &&
            _uiState.value.settings.autoLoadFromBrowser &&
            detectedId != _uiState.value.browserDetectedVideoId &&
            detectedId != currentLoadedId

        _uiState.update {
            it.copy(
                browserCurrentUrl = url,
                browserDetectedVideoId = detectedId,
                browserDetectedTitle = title
            )
        }

        if (shouldAutoInsert && detectedId != null) {
            insertTape(
                videoId = detectedId,
                fallbackTitle = title?.removeSuffix(" - YouTube"),
                resumeFromSaved = true
            )
        }
    }

    // Physical VCR Transport Actions
    fun onPlayPressed() {
        if (_uiState.value.currentTape == null) return
        stopShuttleLoop()
        webViewController.play()
        _uiState.update { it.copy(transportMode = TransportMode.PLAY, playerErrorMessage = null) }
        flashOsd("PLAY ►")
    }

    fun onPausePressed() {
        if (_uiState.value.currentTape == null) return
        stopShuttleLoop()
        webViewController.pause()
        _uiState.update { it.copy(transportMode = TransportMode.PAUSE) }
        flashOsd("PAUSE ❚❚")
    }

    fun onStopPressed() {
        if (_uiState.value.currentTape == null) return
        stopShuttleLoop()
        webViewController.stop()
        _uiState.update {
            it.copy(
                transportMode = TransportMode.STOP,
                currentTimeSeconds = 0.0
            )
        }
        flashOsd("STOP ■")
    }

    fun onRewindPressed() {
        stepSeekBy(-10.0, TransportMode.REW, "REW ◄◄ -10S")
    }

    fun onFastForwardPressed() {
        stepSeekBy(10.0, TransportMode.FFWD, "FFWD ►► +10S")
    }

    fun onEjectPressed() {
        if (_uiState.value.currentTape == null) {
            setShowLoadLinkDialog(true)
            return
        }
        stopShuttleLoop()
        val tape = _uiState.value.currentTape
        val pos = _uiState.value.currentTimeSeconds
        val dur = _uiState.value.durationSeconds
        if (tape != null) {
            viewModelScope.launch {
                repository.saveProgress(tape.videoId, pos, dur)
            }
        }
        webViewController.stop()
        _uiState.update {
            it.copy(
                currentTape = null,
                transportMode = TransportMode.EJECTED,
                currentTimeSeconds = 0.0,
                durationSeconds = 0.0,
                loopStartSeconds = null,
                loopEndSeconds = null,
                playerErrorMessage = null,
                isFullscreenMonitor = false
            )
        }
    }

    fun seekTo(seconds: Double) {
        val dur = _uiState.value.durationSeconds
        val clamped = if (dur > 0.0) seconds.coerceIn(0.0, dur) else seconds.coerceAtLeast(0.0)
        _uiState.update { it.copy(currentTimeSeconds = clamped) }
        webViewController.seekTo(clamped, true)
    }

    // Jog / Shuttle Wheel Controls
    fun selectWheelMode(mode: WheelMode) {
        stopShuttleLoop()
        _uiState.update { it.copy(wheelMode = mode, shuttleMultiplier = 0) }
        flashOsd("DIAL: ${mode.label}")
    }

    fun selectJogStepSeconds(seconds: Int) {
        viewModelScope.launch {
            preferences.setJogStepSeconds(seconds)
        }
        flashOsd("STEP ±${seconds}S")
    }

    fun onJogStep(direction: Int) {
        val state = _uiState.value
        if (state.currentTape == null) return
        val step = direction * state.settings.jogStepSeconds
        val dur = state.durationSeconds
        val target = if (dur > 0.0) {
            (state.currentTimeSeconds + step).coerceIn(0.0, dur)
        } else {
            (state.currentTimeSeconds + step).coerceAtLeast(0.0)
        }
        val prevDelta = state.jogDeltaFeedbackSeconds ?: 0
        val newDelta = prevDelta + step
        _uiState.update {
            it.copy(
                currentTimeSeconds = target,
                jogDeltaFeedbackSeconds = newDelta
            )
        }
        webViewController.seekTo(target, true)

        jogFeedbackJob?.cancel()
        jogFeedbackJob = viewModelScope.launch {
            delay(1100)
            _uiState.update { it.copy(jogDeltaFeedbackSeconds = null) }
        }
    }

    fun onShuttleVelocityChanged(multiplier: Int) {
        if (_uiState.value.currentTape == null) return
        val mode = when {
            multiplier > 0 -> TransportMode.SHUTTLE_FWD
            multiplier < 0 -> TransportMode.SHUTTLE_REV
            else -> TransportMode.PAUSE
        }
        _uiState.update {
            it.copy(
                shuttleMultiplier = multiplier,
                transportMode = mode
            )
        }
        shuttleJob?.cancel()
        if (multiplier != 0) {
            shuttleJob = viewModelScope.launch {
                while (true) {
                    delay(220)
                    val cur = _uiState.value.currentTimeSeconds
                    val dur = _uiState.value.durationSeconds
                    val step = multiplier * 0.65
                    val next = if (dur > 0.0) (cur + step).coerceIn(0.0, dur) else (cur + step).coerceAtLeast(0.0)
                    _uiState.update { it.copy(currentTimeSeconds = next) }
                    webViewController.seekTo(next, true)
                }
            }
        }
    }

    fun onShuttleReleased() {
        stopShuttleLoop()
        if (_uiState.value.currentTape != null) {
            webViewController.play()
            _uiState.update {
                it.copy(
                    shuttleMultiplier = 0,
                    transportMode = TransportMode.PLAY
                )
            }
        }
    }

    private fun stopShuttleLoop() {
        shuttleJob?.cancel()
        shuttleJob = null
        _uiState.update { it.copy(shuttleMultiplier = 0) }
    }

    private fun stepSeekBy(deltaSeconds: Double, flashMode: TransportMode, flashText: String) {
        val state = _uiState.value
        if (state.currentTape == null) return
        val dur = state.durationSeconds
        val target = if (dur > 0.0) {
            (state.currentTimeSeconds + deltaSeconds).coerceIn(0.0, dur)
        } else {
            (state.currentTimeSeconds + deltaSeconds).coerceAtLeast(0.0)
        }
        _uiState.update { it.copy(currentTimeSeconds = target) }
        webViewController.seekTo(target, true)
        flashOsd(flashText)
    }

    // Extra VCR Features: A-B Loop, Speed, Mute, CRT FX, OSD, Counter, Cues, Favorites
    fun setLoopPointA() {
        val tape = _uiState.value.currentTape ?: return
        val pos = _uiState.value.currentTimeSeconds
        val currentEnd = _uiState.value.loopEndSeconds
        val validEnd = if (currentEnd != null && currentEnd > pos + 0.5) currentEnd else null
        _uiState.update { it.copy(loopStartSeconds = pos, loopEndSeconds = validEnd) }
        viewModelScope.launch { repository.saveAbLoop(tape.videoId, pos, validEnd) }
        flashOsd("LOOP A SET")
    }

    fun setLoopPointB() {
        val tape = _uiState.value.currentTape ?: return
        val start = _uiState.value.loopStartSeconds ?: return
        val pos = _uiState.value.currentTimeSeconds
        val end = if (pos > start + 0.5) pos else start + 2.0
        _uiState.update { it.copy(loopEndSeconds = end) }
        viewModelScope.launch { repository.saveAbLoop(tape.videoId, start, end) }
        webViewController.seekTo(start, true)
        flashOsd("A↔B LOOP ON")
    }

    fun clearAbLoop() {
        val tape = _uiState.value.currentTape ?: return
        _uiState.update { it.copy(loopStartSeconds = null, loopEndSeconds = null) }
        viewModelScope.launch { repository.saveAbLoop(tape.videoId, null, null) }
        flashOsd("LOOP CLR")
    }

    fun selectPlaybackSpeed(rate: Float) {
        val tape = _uiState.value.currentTape ?: return
        _uiState.update { it.copy(playbackSpeed = rate) }
        webViewController.setPlaybackRate(rate)
        viewModelScope.launch { repository.savePlaybackSpeed(tape.videoId, rate) }
        flashOsd("SPEED ${rate}X")
    }

    fun toggleMute() {
        val next = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = next) }
        webViewController.setMuted(next)
        flashOsd(if (next) "MUTE ON" else "AUDIO ON")
    }

    fun toggleCrtScanlines() {
        val next = !_uiState.value.settings.crtScanlinesEnabled
        viewModelScope.launch { preferences.setCrtScanlines(next) }
        flashOsd(if (next) "CRT FX ON" else "CRT FX OFF")
    }

    fun toggleOsd() {
        val next = !_uiState.value.settings.osdEnabled
        viewModelScope.launch { preferences.setOsdEnabled(next) }
    }

    fun toggleAutoLoadBrowser(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoLoadFromBrowser(enabled) }
    }

    fun cycleCounterMode() {
        val modes = CounterDisplayMode.entries
        val cur = _uiState.value.settings.counterMode
        val next = modes[(modes.indexOf(cur) + 1) % modes.size]
        viewModelScope.launch { preferences.setCounterMode(next) }
    }

    fun toggleFullscreenMonitor() {
        _uiState.update { it.copy(isFullscreenMonitor = !it.isFullscreenMonitor) }
    }

    fun toggleCurrentTapeFavorite() {
        val tape = _uiState.value.currentTape ?: return
        viewModelScope.launch { repository.toggleFavorite(tape.videoId, !tape.isFavorite) }
    }

    fun toggleTapeFavorite(tape: TapeEntity) {
        viewModelScope.launch { repository.toggleFavorite(tape.videoId, !tape.isFavorite) }
    }

    fun deleteTape(videoId: String) {
        if (_uiState.value.currentTape?.videoId == videoId) {
            onEjectPressed()
        }
        viewModelScope.launch { repository.deleteTape(videoId) }
    }

    fun addCueMarker(label: String) {
        val tape = _uiState.value.currentTape ?: return
        val timestamp = _uiState.value.currentTimeSeconds
        viewModelScope.launch {
            repository.addCueMarker(tape.videoId, timestamp, label)
        }
        _uiState.update { it.copy(showCueDialog = false) }
        flashOsd("CUE SAVED")
    }

    fun jumpToCue(cue: CueMarkerEntity) {
        seekTo(cue.timestampSeconds)
        flashOsd("CUE: ${cue.label.take(10)}")
    }

    fun deleteCue(cue: CueMarkerEntity) {
        viewModelScope.launch { repository.removeCueMarker(cue.id) }
    }

    fun setShowLoadLinkDialog(show: Boolean) {
        _uiState.update { it.copy(showLoadLinkDialog = show) }
    }

    fun setShowCueDialog(show: Boolean) {
        _uiState.update { it.copy(showCueDialog = show) }
    }

    private fun flashOsd(text: String) {
        _uiState.update { it.copy(osdStatusFlash = text) }
        osdFlashJob?.cancel()
        osdFlashJob = viewModelScope.launch {
            delay(1300)
            _uiState.update { it.copy(osdStatusFlash = null) }
        }
    }

    // VcrPlayerCallbacks from YouTube IFrame JS Bridge
    override fun onPlayerReady() {
        webViewController.markReady()
    }

    override fun onStateChanged(ytState: Int) {
        if (_uiState.value.shuttleMultiplier != 0) return
        val newMode = when (ytState) {
            0 -> TransportMode.ENDED
            1 -> TransportMode.PLAY
            2 -> TransportMode.PAUSE
            3 -> TransportMode.BUFFERING
            5 -> TransportMode.STOP
            else -> _uiState.value.transportMode
        }
        _uiState.update {
            it.copy(
                transportMode = newMode,
                playerErrorMessage = if (ytState == 1) null else it.playerErrorMessage
            )
        }
    }

    override fun onTimeUpdate(currentSeconds: Double, durationSeconds: Double) {
        val state = _uiState.value
        if (state.currentTape == null || state.shuttleMultiplier != 0) return

        // Enforce A-B Loop seamlessly
        val loopStart = state.loopStartSeconds
        val loopEnd = state.loopEndSeconds
        if (loopStart != null && loopEnd != null && currentSeconds >= loopEnd) {
            webViewController.seekTo(loopStart, true)
            _uiState.update { it.copy(currentTimeSeconds = loopStart) }
            return
        }

        _uiState.update {
            it.copy(
                currentTimeSeconds = currentSeconds,
                durationSeconds = if (durationSeconds > 0.0) durationSeconds else it.durationSeconds
            )
        }

        if (kotlin.math.abs(currentSeconds - lastSavedPositionSeconds) >= 3.0) {
            lastSavedPositionSeconds = currentSeconds
            viewModelScope.launch {
                repository.saveProgress(
                    state.currentTape.videoId,
                    currentSeconds,
                    durationSeconds
                )
            }
        }
    }

    override fun onVideoMetadata(
        videoId: String,
        title: String,
        author: String,
        durationSeconds: Double
    ) {
        viewModelScope.launch {
            repository.updateMetadataFromPlayer(videoId, title, author, durationSeconds)
        }
    }

    override fun onPlaybackRateChanged(rate: Float) {
        _uiState.update { it.copy(playbackSpeed = rate) }
    }

    override fun onPlayerError(errorCode: Int) {
        val currentTape = _uiState.value.currentTape
        if (currentTape != null &&
            errorCode in setOf(101, 150, 152, 153) &&
            webViewController.engineMode == PlayerEngineMode.IFRAME
        ) {
            val resumePos = _uiState.value.currentTimeSeconds
            _uiState.update {
                it.copy(
                    playerErrorMessage = null,
                    transportMode = TransportMode.BUFFERING
                )
            }
            flashOsd("DIRECT FEED")
            webViewController.switchToDirectFeed(currentTape.videoId, resumePos)
            return
        }

        val message = when (errorCode) {
            101, 150, 152, 153 -> "Playback blocked in embedded mode (Code $errorCode). Open directly in the YouTube Tuner tab."
            100 -> "Video not found or removed."
            else -> "Playback error (Code $errorCode). Try opening in YouTube Tuner."
        }
        _uiState.update {
            it.copy(
                playerErrorMessage = message,
                transportMode = TransportMode.STOP
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopShuttleLoop()
    }

    class Factory(
        private val repository: TapeRepository,
        private val preferences: VcrPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ViewerViewModel(repository, preferences) as T
        }
    }
}
