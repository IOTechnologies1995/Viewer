package com.example.player

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.remote.YouTubeUrlParser
import com.example.ui.theme.BezelGrey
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

private class BrowserUrlBridge(
    private val onUrlUpdate: (String, String?) -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onLocationChanged(url: String, title: String?) {
        handler.post { onUrlUpdate(url, title) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeBrowserScreen(
    isVisible: Boolean,
    autoLoadEnabled: Boolean,
    detectedVideoId: String?,
    detectedTitle: String?,
    pendingTargetUrl: String?,
    onConsumeTargetUrl: () -> Unit,
    onUrlChanged: (url: String, title: String?) -> Unit,
    onInsertVideoIntoDeck: (videoId: String, title: String?) -> Unit,
    onToggleAutoLoad: (Boolean) -> Unit,
    onBackToDeck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    var searchInput by remember { mutableStateOf("") }
    var loadProgress by remember { mutableIntStateOf(100) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    val browserWebView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.parseColor("#0A0B0D"))
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }
            addJavascriptInterface(
                BrowserUrlBridge { url, title -> onUrlChanged(url, title) },
                "ViewerBrowserBridge"
            )
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadProgress = newProgress
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    if (url != null) onUrlChanged(url, view?.title)
                }

                override fun doUpdateVisitedHistory(
                    view: WebView?,
                    url: String?,
                    isReload: Boolean
                ) {
                    super.doUpdateVisitedHistory(view, url, isReload)
                    canGoBack = view?.canGoBack() ?: false
                    canGoForward = view?.canGoForward() ?: false
                    if (url != null) onUrlChanged(url, view?.title)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    canGoBack = view?.canGoBack() ?: false
                    canGoForward = view?.canGoForward() ?: false
                    if (url != null) onUrlChanged(url, view?.title)
                    view?.evaluateJavascript(
                        """
                        (function() {
                          if (window.__viewerHooked) return;
                          window.__viewerHooked = true;
                          var lastUrl = location.href;
                          setInterval(function() {
                            if (location.href !== lastUrl) {
                              lastUrl = location.href;
                              if (window.ViewerBrowserBridge) {
                                window.ViewerBrowserBridge.onLocationChanged(location.href, document.title);
                              }
                            }
                          }, 500);
                        })();
                        """.trimIndent(),
                        null
                    )
                }
            }
            loadUrl("https://m.youtube.com")
        }
    }

    // Pause browser media whenever user leaves the YouTube Tuner tab
    LaunchedEffect(isVisible) {
        if (!isVisible) {
            browserWebView.evaluateJavascript(
                "document.querySelectorAll('video,audio').forEach(function(m){m.pause();});",
                null
            )
        }
    }

    // Load externally requested URL (e.g. fallback from embed-blocked video or search)
    LaunchedEffect(pendingTargetUrl) {
        if (!pendingTargetUrl.isNullOrBlank()) {
            browserWebView.loadUrl(pendingTargetUrl)
            onConsumeTargetUrl()
        }
    }

    DisposableEffect(browserWebView) {
        onDispose {
            browserWebView.destroy()
        }
    }

    BackHandler(enabled = isVisible) {
        if (browserWebView.canGoBack()) {
            browserWebView.goBack()
        } else {
            onBackToDeck()
        }
    }

    fun submitSearchOrUrl() {
        val query = searchInput.trim()
        if (query.isEmpty()) return
        keyboard?.hide()
        val videoId = YouTubeUrlParser.extractVideoId(query)
        if (videoId != null) {
            onInsertVideoIntoDeck(videoId, null)
        } else if (query.startsWith("http://") || query.startsWith("https://")) {
            browserWebView.loadUrl(query)
        } else {
            browserWebView.loadUrl(YouTubeUrlParser.buildMobileSearchUrl(query))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChassisBlack)
    ) {
        // Hardware Tuner Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeckPanelDark)
                .border(1.dp, BezelGrey)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    placeholder = {
                        Text(
                            "Search YouTube or paste video link...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EngravedSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submitSearchOrUrl() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VfdCyan,
                        unfocusedBorderColor = BezelGrey,
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                        focusedContainerColor = VfdGlassBlack,
                        unfocusedContainerColor = VfdGlassBlack,
                        cursorColor = VfdCyan
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tuner_search_input")
                )

                Button(
                    onClick = { submitSearchOrUrl() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VfdCyan,
                        contentColor = ChassisBlack
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tuner_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search YouTube",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Navigation & Auto-Insert Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { if (browserWebView.canGoBack()) browserWebView.goBack() },
                        enabled = canGoBack
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (canGoBack) CrispWhite else EngravedSilver
                        )
                    }
                    IconButton(
                        onClick = { if (browserWebView.canGoForward()) browserWebView.goForward() },
                        enabled = canGoForward
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Forward",
                            tint = if (canGoForward) CrispWhite else EngravedSilver
                        )
                    }
                    IconButton(onClick = { browserWebView.loadUrl("https://m.youtube.com") }) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "YouTube Home",
                            tint = CrispWhite
                        )
                    }
                    IconButton(onClick = { browserWebView.reload() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reload",
                            tint = CrispWhite
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "AUTO-DECK",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (autoLoadEnabled) VfdCyan else EngravedSilver
                    )
                    Switch(
                        checked = autoLoadEnabled,
                        onCheckedChange = onToggleAutoLoad,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ChassisBlack,
                            checkedTrackColor = VfdCyan,
                            uncheckedThumbColor = CrispSilver,
                            uncheckedTrackColor = ButtonSurfaceGrey
                        )
                    )
                }
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                color = VfdCyan,
                trackColor = DeckSurfaceGrey,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }

        // Main YouTube WebView + Insert Tape Banner
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { browserWebView },
                update = { it.visibility = if (isVisible) View.VISIBLE else View.GONE },
                modifier = Modifier.fillMaxSize()
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = detectedVideoId != null,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            ) {
                val vid = detectedVideoId.orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(VfdCyanContainer)
                        .border(1.5.dp, VfdCyan, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "TAPE DETECTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = VfdCyan
                        )
                        Text(
                            text = detectedTitle?.removeSuffix(" - YouTube")?.ifBlank { "ID: $vid" }
                                ?: "ID: $vid",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            browserWebView.evaluateJavascript(
                                "document.querySelectorAll('video,audio').forEach(function(m){m.pause();});",
                                null
                            )
                            onInsertVideoIntoDeck(vid, detectedTitle?.removeSuffix(" - YouTube"))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VfdCyan,
                            contentColor = ChassisBlack
                        ),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("insert_detected_tape_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_insert_tape),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
