package com.example

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.example.ui.NativeBootSplashView
import com.example.ui.WebAppScreen
import com.example.ui.theme.NachoCarrosTheme

class MainActivity : ComponentActivity() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var rootContainer: FrameLayout? = null
    private var splashView: NativeBootSplashView? = null
    private var minTimeElapsed = false
    private var isInitialWebLoading = true
    private var hasWebError = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        val container = FrameLayout(this).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        var timerScheduled = false
        var webAppAttached = false
        val mountWebAppOnce = {
            if (!webAppAttached && !isFinishing && !isDestroyed) {
                webAppAttached = true
                attachComposeWebApp(container)
            }
        }
        val nativeSplash = NativeBootSplashView(
            context = this,
            onFirstVideoFrame = {
                if (!timerScheduled) {
                    timerScheduled = true
                    mainHandler.postDelayed({
                        minTimeElapsed = true
                        maybeDismissSplash()
                    }, 5000L)
                }
                // Let the hardware video decoder spin up smoothly before Chromium initializes underneath
                mainHandler.postDelayed({ mountWebAppOnce() }, 350L)
            }
        ).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        container.addView(nativeSplash)
        rootContainer = container
        splashView = nativeSplash
        setContentView(container)

        // Fallback so WebView always starts loading even if a device delays first-frame callback
        mainHandler.postDelayed({
            mountWebAppOnce()
        }, 1200L)

        // Safety fallback in case a device never emits the first-frame callback
        mainHandler.postDelayed({
            if (!timerScheduled) {
                timerScheduled = true
                minTimeElapsed = true
                maybeDismissSplash()
            }
        }, 6500L)
    }

    private fun attachComposeWebApp(container: FrameLayout) {
        val composeView = ComposeView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                NachoCarrosTheme {
                    WebAppScreen(
                        onLoadingStateChanged = { progress, isInitial, hasError ->
                            splashView?.setProgress(progress)
                            isInitialWebLoading = isInitial
                            hasWebError = hasError
                            maybeDismissSplash()
                        }
                    )
                }
            }
        }
        // Add beneath the native splash overlay so the animation stays seamless in front
        container.addView(composeView, 0)
    }

    private fun maybeDismissSplash() {
        val activeSplash = splashView ?: return
        if (hasWebError || (minTimeElapsed && !isInitialWebLoading)) {
            splashView = null
            activeSplash.dismissSmoothly {
                rootContainer?.removeView(activeSplash)
            }
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
