package com.example.player

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.example.BuildConfig

interface VcrPlayerCallbacks {
    fun onPlayerReady()
    fun onStateChanged(ytState: Int)
    fun onTimeUpdate(currentSeconds: Double, durationSeconds: Double)
    fun onVideoMetadata(videoId: String, title: String, author: String, durationSeconds: Double)
    fun onPlaybackRateChanged(rate: Float)
    fun onPlayerError(errorCode: Int)
}

enum class PlayerEngineMode {
    IFRAME,
    DIRECT_MOBILE
}

class VcrJsBridge(
    private val callbacks: VcrPlayerCallbacks
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        mainHandler.post { callbacks.onPlayerReady() }
    }

    @JavascriptInterface
    fun onStateChange(state: Int) {
        mainHandler.post { callbacks.onStateChanged(state) }
    }

    @JavascriptInterface
    fun onTimeUpdate(currentSeconds: Double, durationSeconds: Double) {
        mainHandler.post { callbacks.onTimeUpdate(currentSeconds, durationSeconds) }
    }

    @JavascriptInterface
    fun onVideoMeta(videoId: String, title: String, author: String, durationSeconds: Double) {
        mainHandler.post {
            callbacks.onVideoMetadata(videoId, title, author, durationSeconds)
        }
    }

    @JavascriptInterface
    fun onPlaybackRateChange(rate: Double) {
        mainHandler.post { callbacks.onPlaybackRateChanged(rate.toFloat()) }
    }

    @JavascriptInterface
    fun onError(code: Int) {
        mainHandler.post { callbacks.onPlayerError(code) }
    }
}

class VcrWebViewController {
    companion object {
        val APP_ORIGIN: String = "https://${BuildConfig.APPLICATION_ID}"
        const val CHROME_MOBILE_UA: String =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    }

    private var webView: WebView? = null
    private var isPlayerReady: Boolean = false
    private var pendingVideoId: String? = null
    private var pendingStartSeconds: Double = 0.0

    var engineMode: PlayerEngineMode = PlayerEngineMode.IFRAME
        private set
    var directTargetVideoId: String? = null
        private set
    var directStartSeconds: Double = 0.0
        private set

    fun attach(webView: WebView) {
        this.webView = webView
    }

    fun detach() {
        this.webView = null
        this.isPlayerReady = false
    }

    fun markReady() {
        isPlayerReady = true
        val queuedId = pendingVideoId
        if (queuedId != null) {
            val start = pendingStartSeconds
            pendingVideoId = null
            loadVideo(queuedId, start)
        }
    }

    fun loadVideo(videoId: String, startSeconds: Double = 0.0) {
        if (engineMode != PlayerEngineMode.IFRAME) {
            engineMode = PlayerEngineMode.IFRAME
            directTargetVideoId = null
            isPlayerReady = false
            pendingVideoId = videoId
            pendingStartSeconds = startSeconds
            webView?.post {
                webView?.loadDataWithBaseURL(
                    APP_ORIGIN,
                    YouTubePlayerHtml.build(APP_ORIGIN),
                    "text/html",
                    "utf-8",
                    null
                )
            }
            return
        }

        if (!isPlayerReady || webView == null) {
            pendingVideoId = videoId
            pendingStartSeconds = startSeconds
            return
        }
        val escapedId = videoId.replace("'", "")
        eval("window.vcrLoadVideo && window.vcrLoadVideo('$escapedId', $startSeconds);")
    }

    fun switchToDirectFeed(videoId: String, startSeconds: Double = 0.0) {
        engineMode = PlayerEngineMode.DIRECT_MOBILE
        directTargetVideoId = videoId
        directStartSeconds = startSeconds
        isPlayerReady = false
        pendingVideoId = null
        val escapedId = videoId.replace("'", "")
        webView?.post {
            webView?.loadUrl("https://m.youtube.com/watch?v=$escapedId")
        }
    }

    fun injectDirectFeedHookIfNeeded() {
        if (engineMode != PlayerEngineMode.DIRECT_MOBILE) return
        val vid = directTargetVideoId?.replace("'", "").orEmpty()
        val startSec = directStartSeconds
        eval(YouTubeDirectFeedHook.buildJs(vid, startSec))
    }

    fun play() = eval("window.vcrPlay && window.vcrPlay();")

    fun pause() = eval("window.vcrPause && window.vcrPause();")

    fun stop() = eval("window.vcrStop && window.vcrStop();")

    fun seekTo(seconds: Double, allowSeekAhead: Boolean = true) {
        val clamped = seconds.coerceAtLeast(0.0)
        eval("window.vcrSeekTo && window.vcrSeekTo($clamped, $allowSeekAhead);")
    }

    fun setPlaybackRate(rate: Float) {
        eval("window.vcrSetRate && window.vcrSetRate($rate);")
    }

    fun setMuted(muted: Boolean) {
        eval("window.vcrSetMuted && window.vcrSetMuted($muted);")
    }

    private fun eval(js: String) {
        webView?.post {
            webView?.evaluateJavascript(js, null)
        }
    }
}

object YouTubePlayerHtml {
    fun build(appOrigin: String): String = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <meta name="referrer" content="strict-origin-when-cross-origin" />
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              background-color: #040709;
              overflow: hidden;
            }
            #player {
              position: absolute;
              top: 0;
              left: 0;
              width: 100%;
              height: 100%;
              border: 0;
            }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var player = null;
            var ready = false;
            var pendingLoad = null;
            var timeTimer = null;
            var lastMetaId = '';

            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                width: '100%',
                height: '100%',
                host: 'https://www.youtube.com',
                playerVars: {
                  autoplay: 1,
                  controls: 0,
                  disablekb: 1,
                  enablejsapi: 1,
                  fs: 0,
                  iv_load_policy: 3,
                  modestbranding: 1,
                  playsinline: 1,
                  rel: 0,
                  origin: '$appOrigin'
                },
                events: {
                  'onReady': handleReady,
                  'onStateChange': handleStateChange,
                  'onPlaybackRateChange': handleRateChange,
                  'onError': handleError
                }
              });
              try {
                var iframe = document.querySelector('#player');
                if (iframe && iframe.tagName === 'IFRAME') {
                  iframe.setAttribute('referrerpolicy', 'strict-origin-when-cross-origin');
                }
              } catch (e) {}
            }

            function handleReady() {
              ready = true;
              if (window.VcrBridge) {
                window.VcrBridge.onReady();
              }
              if (pendingLoad) {
                var req = pendingLoad;
                pendingLoad = null;
                window.vcrLoadVideo(req.id, req.start);
              }
              startTimeLoop();
            }

            function startTimeLoop() {
              if (timeTimer) clearInterval(timeTimer);
              timeTimer = setInterval(function() {
                if (!player || !ready) return;
                try {
                  var cur = player.getCurrentTime ? (player.getCurrentTime() || 0) : 0;
                  var dur = player.getDuration ? (player.getDuration() || 0) : 0;
                  if (window.VcrBridge) {
                    window.VcrBridge.onTimeUpdate(cur, dur);
                  }
                  if (player.getVideoData) {
                    var data = player.getVideoData();
                    if (data && data.video_id && data.title && data.video_id !== lastMetaId) {
                      lastMetaId = data.video_id;
                      window.VcrBridge.onVideoMeta(
                        data.video_id || '',
                        data.title || '',
                        data.author || '',
                        dur
                      );
                    }
                  }
                } catch (e) {}
              }, 250);
            }

            function handleStateChange(e) {
              if (window.VcrBridge) {
                window.VcrBridge.onStateChange(e.data);
              }
              if (e.data === 1 && player && player.getVideoData) {
                try {
                  var data = player.getVideoData();
                  var dur = player.getDuration ? (player.getDuration() || 0) : 0;
                  if (data && data.video_id && data.title) {
                    lastMetaId = data.video_id;
                    window.VcrBridge.onVideoMeta(data.video_id, data.title, data.author || '', dur);
                  }
                } catch (err) {}
              }
            }

            function handleRateChange(e) {
              if (window.VcrBridge) {
                window.VcrBridge.onPlaybackRateChange(e.data);
              }
            }

            function handleError(e) {
              if (window.VcrBridge) {
                window.VcrBridge.onError(e.data);
              }
            }

            window.vcrLoadVideo = function(videoId, startSec) {
              lastMetaId = '';
              if (!ready || !player) {
                pendingLoad = { id: videoId, start: startSec || 0 };
                return;
              }
              player.loadVideoById({
                videoId: videoId,
                startSeconds: startSec || 0
              });
            };

            window.vcrPlay = function() {
              if (ready && player) player.playVideo();
            };

            window.vcrPause = function() {
              if (ready && player) player.pauseVideo();
            };

            window.vcrStop = function() {
              if (ready && player) {
                player.pauseVideo();
                player.seekTo(0, true);
              }
            };

            window.vcrSeekTo = function(sec, allowAhead) {
              if (ready && player) {
                player.seekTo(sec, allowAhead !== false);
              }
            };

            window.vcrSetRate = function(rate) {
              if (ready && player) {
                player.setPlaybackRate(rate);
              }
            };

            window.vcrSetMuted = function(muted) {
              if (ready && player) {
                if (muted) player.mute();
                else player.unMute();
              }
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}

object YouTubeDirectFeedHook {
    fun buildJs(videoId: String, startSeconds: Double): String = """
        (function() {
          if (!document.getElementById('viewer-vcr-css')) {
            var style = document.createElement('style');
            style.id = 'viewer-vcr-css';
            style.textContent = `
              html, body {
                margin: 0 !important;
                padding: 0 !important;
                width: 100% !important;
                height: 100% !important;
                overflow: hidden !important;
                background: #040709 !important;
              }
              ytm-header-bar-renderer,
              #header-bar,
              ytm-watch-metadata,
              ytm-item-section-renderer,
              ytm-section-list-renderer,
              ytm-engagement-panel-section-list-renderer,
              .ytm-autonav-bar,
              .watch-below-the-player {
                display: none !important;
              }
              #player-container-id,
              .player-container {
                position: fixed !important;
                top: 0 !important;
                left: 0 !important;
                width: 100vw !important;
                height: 100vh !important;
                max-height: 100vh !important;
                z-index: 99999 !important;
                background: #040709 !important;
              }
              #movie_player,
              .html5-video-player {
                width: 100% !important;
                height: 100% !important;
                background: #040709 !important;
              }
              video.html5-main-video {
                width: 100% !important;
                height: 100% !important;
                object-fit: contain !important;
              }
              .ytp-chrome-top,
              .ytp-chrome-bottom,
              .ytp-watermark,
              .player-controls-top,
              .player-controls-bottom,
              .player-controls-middle {
                opacity: 0 !important;
                pointer-events: none !important;
              }
            `;
            document.head.appendChild(style);
          }

          function getVid() {
            return document.querySelector('video.html5-main-video') || document.querySelector('video');
          }

          window.vcrPlay = function() {
            var v = getVid();
            if (v) v.play().catch(function(){});
          };
          window.vcrPause = function() {
            var v = getVid();
            if (v) v.pause();
          };
          window.vcrStop = function() {
            var v = getVid();
            if (v) { v.pause(); v.currentTime = 0; }
          };
          window.vcrSeekTo = function(sec) {
            var v = getVid();
            if (v && !isNaN(sec)) {
              v.currentTime = sec;
            }
          };
          window.vcrSetRate = function(rate) {
            var v = getVid();
            if (v) v.playbackRate = rate;
          };
          window.vcrSetMuted = function(muted) {
            var v = getVid();
            if (v) v.muted = !!muted;
          };

          if (window.__viewerDirectTimer) clearInterval(window.__viewerDirectTimer);
          var appliedInitialStart = false;
          var reportedMeta = false;
          var lastState = -99;

          window.__viewerDirectTimer = setInterval(function() {
            var v = getVid();
            if (!v) return;
            var isAd = !!document.querySelector('.ad-showing');

            if (!appliedInitialStart && v.readyState >= 1) {
              appliedInitialStart = true;
              if ($startSeconds > 1.0 && !isAd) {
                try { v.currentTime = $startSeconds; } catch (e) {}
              }
              v.play().catch(function(){});
            }

            if (!isAd && window.VcrBridge) {
              var cur = isFinite(v.currentTime) ? v.currentTime : 0;
              var dur = isFinite(v.duration) ? v.duration : 0;
              window.VcrBridge.onTimeUpdate(cur, dur);

              var st = v.ended ? 0 : (v.paused ? 2 : 1);
              if (st !== lastState) {
                lastState = st;
                window.VcrBridge.onStateChange(st);
              }

              if (!reportedMeta && dur > 0) {
                reportedMeta = true;
                var cleanTitle = (document.title || '').replace(/ - YouTube$/i, '').trim();
                window.VcrBridge.onVideoMeta('$videoId', cleanTitle, '', dur);
              }
            }
          }, 250);
        })();
    """.trimIndent()
}
