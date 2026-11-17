package com.example.player

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.BezelGrey
import com.example.ui.theme.BrushedGrey
import com.example.ui.theme.ButtonSurfaceGrey
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeckPanelDark
import com.example.ui.theme.DeckSurfaceGrey
import com.example.ui.theme.EngravedSilver
import com.example.ui.theme.VfdCyan
import com.example.ui.theme.VfdCyanContainer
import com.example.ui.theme.VfdGlassBlack

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeWebViewMonitor(
    isVisible: Boolean,
    uiState: VcrDeckUiState,
    controller: VcrWebViewController,
    callbacks: VcrPlayerCallbacks,
    onOpenTuner: () -> Unit,
    onOpenLoadLink: () -> Unit,
    onWatchInTunerFallback: (String) -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(AndroidColor.parseColor("#040709"))
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                loadWithOverviewMode = true
                useWideViewPort = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                userAgentString = VcrWebViewController.CHROME_MOBILE_UA
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString().orEmpty()
                    if (controller.engineMode == PlayerEngineMode.DIRECT_MOBILE) {
                        return !(url.startsWith("http://") || url.startsWith("https://"))
                    }
                    return url.contains("youtube.com/watch")
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    controller.injectDirectFeedHookIfNeeded()
                }
            }
            addJavascriptInterface(VcrJsBridge(callbacks), "VcrBridge")
            loadDataWithBaseURL(
                VcrWebViewController.APP_ORIGIN,
                YouTubePlayerHtml.build(VcrWebViewController.APP_ORIGIN),
                "text/html",
                "utf-8",
                null
            )
        }
    }

    DisposableEffect(webView) {
        controller.attach(webView)
        onDispose {
            controller.detach()
            webView.destroy()
        }
    }

    val outerBezelShape = RoundedCornerShape(14.dp)
    val screenShape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(BezelGrey, DeckSurfaceGrey, DeckPanelDark)
                ),
                shape = outerBezelShape
            )
            .border(1.5.dp, BrushedGrey, outerBezelShape)
            .padding(10.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Monitor Bezel Header with Trinitron-style badge and fullscreen toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp, start = 4.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (uiState.currentTape != null) VfdCyan else BrushedGrey
                            )
                    )
                    Text(
                        text = if (uiState.currentTape != null) {
                            "CH-03  ${uiState.currentTape.title}"
                        } else {
                            "CH-03  AUX / VIDEO IN"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (uiState.currentTape != null) CrispWhite else EngravedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (uiState.currentTape != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(ButtonSurfaceGrey)
                                .border(1.dp, BezelGrey, RoundedCornerShape(4.dp))
                                .clickable { onOpenLoadLink() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "LOAD URL",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrispSilver
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("monitor_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isFullscreenMonitor) {
                                Icons.Default.FullscreenExit
                            } else {
                                Icons.Default.Fullscreen
                            },
                            contentDescription = stringResource(R.string.cd_fullscreen),
                            tint = VfdCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Inner Recessed CRT Screen Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (uiState.isFullscreenMonitor) {
                            Modifier.weight(1f, fill = false).aspectRatio(16f / 9f)
                        } else {
                            Modifier.aspectRatio(16f / 9f)
                        }
                    )
                    .clip(screenShape)
                    .background(VfdGlassBlack)
                    .border(2.dp, ChassisBlack, screenShape)
            ) {
                // Keep WebView mounted underneath so YT IFrame API stays warm
                AndroidView(
                    factory = { webView },
                    update = { it.visibility = if (isVisible) View.VISIBLE else View.GONE },
                    modifier = Modifier.fillMaxSize()
                )

                // Empty Cassette Bay State
                if (uiState.currentTape == null || uiState.transportMode == TransportMode.EJECTED) {
                    EmptyCassetteBayOverlay(
                        onOpenTuner = onOpenTuner,
                        onOpenLoadLink = onOpenLoadLink
                    )
                }

                // Error Fallback Overlay (e.g. if video blocks embedding)
                val errMsg = uiState.playerErrorMessage
                if (errMsg != null && uiState.currentTape != null) {
                    EmbedErrorOverlay(
                        message = errMsg,
                        videoId = uiState.currentTape.videoId,
                        onWatchInTuner = onWatchInTunerFallback
                    )
                }

                // CRT Scanlines & Phosphor Vignette Overlay
                if (uiState.settings.crtScanlinesEnabled && uiState.currentTape != null) {
                    CrtScanlinesOverlay(modifier = Modifier.fillMaxSize())
                }

                // VCR Green/Cyan On-Screen Display (OSD)
                if (uiState.settings.osdEnabled && uiState.currentTape != null) {
                    VcrOsdOverlay(
                        uiState = uiState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyCassetteBayOverlay(
    onOpenTuner: () -> Unit,
    onOpenLoadLink: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0A1B22), VfdGlassBlack)
                )
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tv,
                contentDescription = null,
                tint = VfdCyan,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = stringResource(R.string.empty_tape_title),
                style = MaterialTheme.typography.titleMedium,
                color = VfdCyan,
                letterSpacing = 1.5.sp
            )
            Text(
                text = stringResource(R.string.empty_tape_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = CrispSilver,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenTuner,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VfdCyan,
                        contentColor = ChassisBlack
                    ),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("empty_open_tuner_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_open_tuner),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                OutlinedButton(
                    onClick = onOpenLoadLink,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CrispSilver),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispWhite),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("empty_load_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_paste_link),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun EmbedErrorOverlay(
    message: String,
    videoId: String,
    onWatchInTuner: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChassisBlack.copy(alpha = 0.92f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "SIGNAL LOCKED BY PUBLISHER",
                style = MaterialTheme.typography.titleMedium,
                color = VfdCyan
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = CrispSilver,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = { onWatchInTuner(videoId) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = VfdCyan,
                    contentColor = ChassisBlack
                ),
                shape = RoundedCornerShape(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VideoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("OPEN IN YOUTUBE TUNER", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CrtScanlinesOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val step = 5f
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = Color.Black.copy(alpha = 0.22f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.5f
            )
            y += step
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f)),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.maxDimension * 0.72f
            )
        )
    }
}

@Composable
private fun VcrOsdOverlay(
    uiState: VcrDeckUiState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // Top-left Transport OSD
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .background(VfdGlassBlack.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val modeText = uiState.osdStatusFlash ?: uiState.transportMode.osdLabel
            Text(
                text = modeText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = VfdCyan
            )
            if (uiState.playbackSpeed != 1.0f) {
                Text(
                    text = "${uiState.playbackSpeed}X",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrispWhite
                )
            }
            if (uiState.loopStartSeconds != null && uiState.loopEndSeconds != null) {
                Text(
                    text = "A↔B",
                    style = MaterialTheme.typography.labelSmall,
                    color = VfdCyan
                )
            }
        }

        // Top-right Timecode OSD
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .background(VfdGlassBlack.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = formatVcrTimecode(uiState.currentTimeSeconds),
                style = MaterialTheme.typography.labelMedium,
                color = VfdCyan
            )
        }

        // Center Jog Delta Feedback Flash
        AnimatedVisibility(
            visible = uiState.jogDeltaFeedbackSeconds != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val delta = uiState.jogDeltaFeedbackSeconds ?: 0
            val prefix = if (delta >= 0) "+" else ""
            Box(
                modifier = Modifier
                    .background(VfdCyanContainer.copy(alpha = 0.9f), RoundedCornerShape(6.dp))
                    .border(1.dp, VfdCyan, RoundedCornerShape(6.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "SHUTTLE ${prefix}${delta}s",
                    style = MaterialTheme.typography.labelLarge,
                    color = VfdCyan
                )
            }
        }
    }
}
