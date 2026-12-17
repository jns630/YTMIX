package com.personal.mixradio.ui.components

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class HiddenPlayerController {
    internal var webView: WebView? = null
    private var pendingVideoId: String? = null
    private var pageLoaded: Boolean = false

    internal fun markLoaded() {
        pageLoaded = true
        val vid = pendingVideoId
        if (vid != null) {
            pendingVideoId = null
            loadVideo(vid)
        }
    }

    fun loadVideo(videoId: String) {
        val wv = webView ?: return
        if (!pageLoaded) {
            pendingVideoId = videoId
            return
        }
        wv.post {
            wv.evaluateJavascript("if (window.loadMixVideo) { window.loadMixVideo('$videoId'); }", null)
        }
    }

    fun play() {
        val wv = webView ?: return
        wv.post {
            wv.evaluateJavascript("if (window.player && window.player.playVideo) { window.player.playVideo(); }", null)
        }
    }

    fun pause() {
        val wv = webView ?: return
        wv.post {
            wv.evaluateJavascript("if (window.player && window.player.pauseVideo) { window.player.pauseVideo(); }", null)
        }
    }
}

/**
 * Hidden YouTube IFrame audio engine tucked behind the opaque MetroBg UI.
 * Uses a 240x160dp viewport with alpha=0.01f (behind the full-screen background)
 * so YouTube's embed player doesn't throttle or refuse to start playback.
 */
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun HiddenYouTubeAudioEngine(
    controller: HiddenPlayerController,
    onStateChanged: (stateCode: Int) -> Unit,
    onProgress: (currentSec: Float, durationSec: Float) -> Unit,
    onError: (errorCode: Int) -> Unit
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val playerHtml = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1">
          <meta name="referrer" content="strict-origin-when-cross-origin">
        </head>
        <body style="margin:0;padding:0;background:#000;overflow:hidden;">
          <div id="player"></div>
          <script>
            var tag = document.createElement('script');
            tag.src = "https://www.youtube.com/iframe_api";
            var firstScriptTag = document.getElementsByTagName('script')[0];
            firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);

            var player = null;
            var pendingVideoId = null;
            var ready = false;
            var progressTimer = null;

            function startPolling() {
              if (progressTimer) clearInterval(progressTimer);
              progressTimer = setInterval(function() {
                if (ready && player && player.getCurrentTime && player.getDuration) {
                  try {
                    var cur = Number(player.getCurrentTime() || 0);
                    var dur = Number(player.getDuration() || 0);
                    if (window.MixRadioBridge) {
                      window.MixRadioBridge.onProgress(cur, dur);
                    }
                  } catch (err) {}
                }
              }, 500);
            }

            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                height: '160',
                width: '240',
                host: 'https://www.youtube.com',
                playerVars: {
                  'autoplay': 1,
                  'controls': 0,
                  'playsinline': 1,
                  'rel': 0,
                  'modestbranding': 1,
                  'disablekb': 1,
                  'fs': 0,
                  'origin': 'https://www.youtube.com'
                },
                events: {
                  'onReady': function() {
                    ready = true;
                    startPolling();
                    if (pendingVideoId) {
                      player.loadVideoById(pendingVideoId);
                      player.unMute();
                      player.setVolume(100);
                      player.playVideo();
                      pendingVideoId = null;
                    }
                  },
                  'onStateChange': function(e) {
                    if (e.data === 1) {
                      try { player.unMute(); player.setVolume(100); } catch (err) {}
                    }
                    if (window.MixRadioBridge) {
                      window.MixRadioBridge.onStateChange(e.data);
                    }
                  },
                  'onError': function(e) {
                    if (window.MixRadioBridge) {
                      window.MixRadioBridge.onError(e.data);
                    }
                  }
                }
              });
            }

            window.loadMixVideo = function(vid) {
              if (ready && player && player.loadVideoById) {
                try {
                  player.loadVideoById(vid);
                  player.unMute();
                  player.setVolume(100);
                  player.playVideo();
                } catch (err) {
                  if (window.MixRadioBridge) window.MixRadioBridge.onError(999);
                }
              } else {
                pendingVideoId = vid;
              }
            };
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    AndroidView(
        modifier = Modifier
            .size(width = 240.dp, height = 160.dp)
            .alpha(0.01f),
        factory = { context ->
            WebView(context).apply {
                isFocusable = false
                isFocusableInTouchMode = false
                isClickable = false
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                settings.userAgentString =
                    "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        controller.markLoaded()
                    }
                }

                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onStateChange(state: Int) {
                            mainHandler.post { onStateChanged(state) }
                        }

                        @JavascriptInterface
                        fun onProgress(current: Float, duration: Float) {
                            mainHandler.post { onProgress(current, duration) }
                        }

                        @JavascriptInterface
                        fun onError(code: Int) {
                            mainHandler.post { onError(code) }
                        }
                    },
                    "MixRadioBridge"
                )

                loadDataWithBaseURL(
                    "https://www.youtube.com/",
                    playerHtml,
                    "text/html",
                    "utf-8",
                    null
                )
                controller.webView = this
            }
        }
    )
}
