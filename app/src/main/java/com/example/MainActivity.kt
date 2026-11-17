package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.VcrPreferences
import com.example.data.local.ViewerDatabase
import com.example.data.repository.TapeRepository
import com.example.player.MainDestination
import com.example.player.YouTubeBrowserScreen
import com.example.ui.ViewerViewModel
import com.example.ui.screens.AddCueMarkerDialog
import com.example.ui.screens.LoadTapeDialog
import com.example.ui.screens.TapeLibraryScreen
import com.example.ui.screens.VcrDeckScreen
import com.example.ui.theme.BezelGrey
import com.example.ui.theme.BrushedGrey
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeckPanelDark
import com.example.ui.theme.EngravedSilver
import com.example.ui.theme.VfdCyan
import com.example.ui.theme.VfdCyanContainer
import com.example.ui.theme.ViewerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ViewerViewModel by viewModels {
        val db = ViewerDatabase.getInstance(applicationContext)
        val repository = TapeRepository(db.viewerDao())
        val prefs = VcrPreferences(applicationContext)
        ViewerViewModel.Factory(repository, prefs)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            ViewerTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                Scaffold(
                    containerColor = ChassisBlack,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { _ ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ChassisBlack)
                    ) {
                        // Hide chassis header & bottom switcher during fullscreen CRT mode
                        if (!uiState.isFullscreenMonitor) {
                            ViewerChassisHeader(
                                hasTape = uiState.currentTape != null,
                                onOpenLoadLink = { viewModel.setShowLoadLinkDialog(true) }
                            )
                        }

                        // Persistent layered destinations so WebViews never reset when switching tabs
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .then(
                                    if (uiState.isFullscreenMonitor) {
                                        Modifier.statusBarsPadding().navigationBarsPadding()
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            val isDeck = uiState.destination == MainDestination.DECK
                            val isTuner = uiState.destination == MainDestination.YOUTUBE
                            val isTapes = uiState.destination == MainDestination.TAPES

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (isDeck) 2f else 0f)
                                    .alpha(if (isDeck) 1f else 0f)
                            ) {
                                VcrDeckScreen(
                                    isMonitorVisible = isDeck,
                                    uiState = uiState,
                                    webViewController = viewModel.webViewController,
                                    playerCallbacks = viewModel,
                                    onOpenTuner = { viewModel.selectDestination(MainDestination.YOUTUBE) },
                                    onOpenLoadLink = { viewModel.setShowLoadLinkDialog(true) },
                                    onWatchInTunerFallback = { viewModel.openVideoInTunerFallback(it) },
                                    onToggleFullscreen = { viewModel.toggleFullscreenMonitor() },
                                    onCycleCounterMode = { viewModel.cycleCounterMode() },
                                    onSeekToSeconds = { viewModel.seekTo(it) },
                                    onRewind = { viewModel.onRewindPressed() },
                                    onPlay = { viewModel.onPlayPressed() },
                                    onPause = { viewModel.onPausePressed() },
                                    onStop = { viewModel.onStopPressed() },
                                    onFastForward = { viewModel.onFastForwardPressed() },
                                    onEject = { viewModel.onEjectPressed() },
                                    onSelectWheelMode = { viewModel.selectWheelMode(it) },
                                    onSelectJogStep = { viewModel.selectJogStepSeconds(it) },
                                    onJogStep = { viewModel.onJogStep(it) },
                                    onShuttleVelocityChange = { viewModel.onShuttleVelocityChanged(it) },
                                    onShuttleRelease = { viewModel.onShuttleReleased() },
                                    onSetLoopA = { viewModel.setLoopPointA() },
                                    onSetLoopB = { viewModel.setLoopPointB() },
                                    onClearLoop = { viewModel.clearAbLoop() },
                                    onSelectSpeed = { viewModel.selectPlaybackSpeed(it) },
                                    onToggleMute = { viewModel.toggleMute() },
                                    onToggleCrtFx = { viewModel.toggleCrtScanlines() },
                                    onToggleOsd = { viewModel.toggleOsd() },
                                    onToggleFavorite = { viewModel.toggleCurrentTapeFavorite() },
                                    onOpenAddCue = { viewModel.setShowCueDialog(true) },
                                    onJumpToCue = { viewModel.jumpToCue(it) },
                                    onDeleteCue = { viewModel.deleteCue(it) }
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (isTuner) 2f else 0f)
                                    .alpha(if (isTuner) 1f else 0f)
                            ) {
                                YouTubeBrowserScreen(
                                    isVisible = isTuner,
                                    autoLoadEnabled = uiState.settings.autoLoadFromBrowser,
                                    detectedVideoId = uiState.browserDetectedVideoId,
                                    detectedTitle = uiState.browserDetectedTitle,
                                    pendingTargetUrl = uiState.browserTargetUrlToLoad,
                                    onConsumeTargetUrl = { viewModel.consumeBrowserTargetUrl() },
                                    onUrlChanged = { url, title -> viewModel.onBrowserUrlChanged(url, title) },
                                    onInsertVideoIntoDeck = { vid, title ->
                                        viewModel.insertTape(vid, fallbackTitle = title, resumeFromSaved = true)
                                    },
                                    onToggleAutoLoad = { viewModel.toggleAutoLoadBrowser(it) },
                                    onBackToDeck = { viewModel.selectDestination(MainDestination.DECK) }
                                )
                            }

                            if (isTapes) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(3f)
                                ) {
                                    TapeLibraryScreen(
                                        tapes = uiState.allTapes,
                                        activeVideoId = uiState.currentTape?.videoId,
                                        onSelectTape = { tape ->
                                            viewModel.insertTape(
                                                videoId = tape.videoId,
                                                fallbackTitle = tape.title,
                                                resumeFromSaved = true
                                            )
                                        },
                                        onToggleFavorite = { viewModel.toggleTapeFavorite(it) },
                                        onDeleteTape = { viewModel.deleteTape(it) },
                                        onOpenLoadLink = { viewModel.setShowLoadLinkDialog(true) },
                                        onOpenTuner = { viewModel.selectDestination(MainDestination.YOUTUBE) },
                                        onBackToDeck = { viewModel.selectDestination(MainDestination.DECK) }
                                    )
                                }
                            }
                        }

                        if (!uiState.isFullscreenMonitor) {
                            ViewerBottomHardwareNav(
                                currentDestination = uiState.destination,
                                onSelectDestination = { viewModel.selectDestination(it) }
                            )
                        }
                    }

                    if (uiState.showLoadLinkDialog) {
                        LoadTapeDialog(
                            onDismiss = { viewModel.setShowLoadLinkDialog(false) },
                            onInsertVideoId = { vid ->
                                viewModel.insertTape(vid, resumeFromSaved = false)
                            },
                            onSearchYouTube = { query ->
                                viewModel.openSearchInBrowser(query)
                            }
                        )
                    }

                    if (uiState.showCueDialog) {
                        AddCueMarkerDialog(
                            currentTimeSeconds = uiState.currentTimeSeconds,
                            onDismiss = { viewModel.setShowCueDialog(false) },
                            onSaveCue = { label -> viewModel.addCueMarker(label) }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            viewModel.handleIncomingShareText(sharedText)
        }
    }
}

@Composable
private fun ViewerChassisHeader(
    hasTape: Boolean,
    onOpenLoadLink: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeckPanelDark)
            .statusBarsPadding()
            .border(1.dp, BezelGrey)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (hasTape) VfdCyan else BrushedGrey)
            )
            Column {
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite
                )
                Text(
                    text = stringResource(R.string.deck_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = VfdCyan
                )
            }
        }

        IconButton(
            onClick = onOpenLoadLink,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ChassisBlack)
                .border(1.dp, BezelGrey, RoundedCornerShape(8.dp))
                .testTag("header_load_link_button")
        ) {
            Icon(
                imageVector = Icons.Default.AddLink,
                contentDescription = "Load YouTube URL",
                tint = VfdCyan
            )
        }
    }
}

@Composable
private fun ViewerBottomHardwareNav(
    currentDestination: MainDestination,
    onSelectDestination: (MainDestination) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeckPanelDark)
            .border(1.dp, BezelGrey)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HardwareNavTab(
            icon = Icons.Default.Dialpad,
            label = stringResource(R.string.nav_deck),
            selected = currentDestination == MainDestination.DECK,
            onClick = { onSelectDestination(MainDestination.DECK) },
            modifier = Modifier
                .weight(1f)
                .testTag("nav_deck")
        )
        HardwareNavTab(
            icon = Icons.Default.Search,
            label = stringResource(R.string.nav_tuner),
            selected = currentDestination == MainDestination.YOUTUBE,
            onClick = { onSelectDestination(MainDestination.YOUTUBE) },
            modifier = Modifier
                .weight(1f)
                .testTag("nav_youtube")
        )
        HardwareNavTab(
            icon = Icons.Default.VideoLibrary,
            label = stringResource(R.string.nav_tapes),
            selected = currentDestination == MainDestination.TAPES,
            onClick = { onSelectDestination(MainDestination.TAPES) },
            modifier = Modifier
                .weight(1f)
                .testTag("nav_tapes")
        )
    }
}

@Composable
private fun HardwareNavTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (selected) VfdCyanContainer else ChassisBlack)
            .border(
                width = 1.2.dp,
                color = if (selected) VfdCyan else BezelGrey,
                shape = shape
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) VfdCyan else EngravedSilver,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) VfdCyan else CrispSilver
        )
    }
}
