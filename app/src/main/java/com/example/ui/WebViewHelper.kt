package com.example.ui

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Message
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.MimeTypeMap
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.R
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

private val IN_APP_HOST_SUFFIXES = listOf(
    "nachocarroshwbd.vercel.app",
    "vercel.app",
    "accounts.google.com",
    "accounts.youtube.com",
    "firebaseapp.com",
    "web.app",
    "auth0.com",
    "supabase.co",
    "github.com"
)

data class PendingBlobSave(
    val bytes: ByteArray,
    val fileName: String
)

data class StagedUploadItem(
    val uri: Uri,
    val displayName: String,
    val previewBitmap: ImageBitmap?
)

private class BlobDownloadBridge(
    private val onBlobReady: (bytes: ByteArray, mimeType: String, fileName: String) -> Unit
) {
    @JavascriptInterface
    fun onBlobData(dataUrl: String, mimeType: String, fileName: String) {
        val base64Part = dataUrl.substringAfter("base64,", missingDelimiterValue = "")
        if (base64Part.isNotEmpty()) {
            val decoded = runCatching { Base64.decode(base64Part, Base64.DEFAULT) }.getOrNull()
            if (decoded != null) {
                onBlobReady(decoded, mimeType, fileName)
            }
        }
    }
}

private const val TRUSTED_UPDATER_HOST = "nachocarroshwbd.vercel.app"

data class SuggestedBackground(
    val id: String,
    val titleRes: Int,
    val drawableRes: Int,
    val fileName: String
)

val SUGGESTED_BACKGROUNDS: List<SuggestedBackground> = listOf(
    SuggestedBackground(
        id = "garage_neon",
        titleRes = R.string.bg_suggestion_garage_neon,
        drawableRes = R.drawable.img_bg_garage_neon_1797694377006,
        fileName = "fondo_garaje_neon.jpg"
    ),
    SuggestedBackground(
        id = "synthwave",
        titleRes = R.string.bg_suggestion_synthwave,
        drawableRes = R.drawable.img_bg_delorean_synthwave_1797694377166,
        fileName = "fondo_delorean_synthwave.jpg"
    ),
    SuggestedBackground(
        id = "racing_circuit",
        titleRes = R.string.bg_suggestion_circuit,
        drawableRes = R.drawable.img_bg_racing_circuit_1797694377523,
        fileName = "fondo_circuito_nocturno.jpg"
    ),
    SuggestedBackground(
        id = "iridescent_waves",
        titleRes = R.string.bg_suggestion_iridescent,
        drawableRes = R.drawable.img_bg_iridescent_waves_1797694377621,
        fileName = "fondo_ondas_neon.jpg"
    ),
    SuggestedBackground(
        id = "blueprint_grid",
        titleRes = R.string.bg_suggestion_blueprint,
        drawableRes = R.drawable.img_bg_blueprint_grid_1797694379158,
        fileName = "fondo_blueprint.jpg"
    )
)

private class UpdaterMenuBridge(
    private val webView: WebView,
    private val onOpenUpdates: () -> Unit,
    private val onBackgroundButtonClicked: () -> Unit
) {
    private fun isTrustedPage(): Boolean {
        val currentUri = webView.url?.toUri()
        val scheme = currentUri?.scheme?.lowercase()
        val host = currentUri?.host?.lowercase()
        return scheme == "https" && host == TRUSTED_UPDATER_HOST
    }

    @JavascriptInterface
    fun openUpdates() {
        webView.post {
            if (isTrustedPage()) {
                onOpenUpdates()
            }
        }
    }

    @JavascriptInterface
    fun markBackgroundPickerOpen() {
        webView.post {
            if (isTrustedPage()) {
                onBackgroundButtonClicked()
            }
        }
    }
}

private fun injectHamburgerUpdateButton(webView: WebView?, buttonLabel: String) {
    if (webView == null) return
    val escapedLabel = buttonLabel
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\r", "")
        .replace("\n", "")
    val js = """
        (function() {
          var BTN_ID = 'nacho-android-update-btn';
          var VERSION_TEXT = '$escapedLabel';
          var KEYWORDS = ['fijar vista', 'cambiar fondo', 'enviar a drive', 'edici\u00f3n libre'];
          var BG_GRADIENT = [
            'radial-gradient(circle at 0% 0%, #8139DD 0%, transparent 62%)',
            'radial-gradient(circle at 0% 100%, #5948E6 0%, transparent 62%)',
            'radial-gradient(circle at 50% 0%, #C48A9E 0%, transparent 58%)',
            'radial-gradient(circle at 50% 100%, #76B8B8 0%, transparent 60%)',
            'radial-gradient(circle at 100% 0%, #B9CE2D 0%, transparent 62%)',
            'radial-gradient(circle at 100% 100%, #8FDA37 0%, transparent 62%)',
            'linear-gradient(120deg, #743BE0 0%, #9E7EB0 38%, #A8C078 72%, #9DD532 100%)'
          ].join(', ');

          function norm(s) {
            return (s || '').replace(/\s+/g, ' ').trim().toLowerCase();
          }

          function countMatches(text) {
            var count = 0;
            for (var i = 0; i < KEYWORDS.length; i++) {
              if (text.indexOf(KEYWORDS[i]) !== -1) count++;
            }
            return count;
          }

          function isCandidateItem(el) {
            if (!el || el.nodeType !== 1) return false;
            var tag = el.tagName;
            if (tag === 'SCRIPT' || tag === 'STYLE' || tag === 'BODY' || tag === 'HTML') return false;
            if (el.id === BTN_ID) return false;
            var text = norm(el.textContent);
            if (!text || text.length > 64) return false;
            return countMatches(text) === 1;
          }

          function findMenuContainer() {
            var selector = 'button, label, a, [role="button"], [role="menuitem"], div, span';
            var nodes = document.querySelectorAll(selector);
            var leafHits = [];
            for (var i = 0; i < nodes.length; i++) {
              var el = nodes[i];
              if (!isCandidateItem(el)) continue;
              var hasMatchingChild = false;
              var children = el.children;
              for (var c = 0; c < children.length; c++) {
                if (isCandidateItem(children[c])) {
                  hasMatchingChild = true;
                  break;
                }
              }
              if (!hasMatchingChild) {
                leafHits.push(el);
              }
            }
            if (leafHits.length < 2) return null;

            var best = null;
            var bestScore = Infinity;
            for (var a = 0; a < leafHits.length; a++) {
              var parent = leafHits[a].parentElement;
              var depth = 0;
              while (parent && parent !== document.body && parent !== document.documentElement && depth < 6) {
                var matches = countMatches(norm(parent.textContent));
                if (matches >= 2) {
                  var childCount = parent.children.length;
                  if (childCount >= 2 && childCount <= 16) {
                    var len = (parent.textContent || '').length;
                    var score = depth * 1000 + len;
                    if (score < bestScore) {
                      bestScore = score;
                      best = parent;
                    }
                  }
                  break;
                }
                parent = parent.parentElement;
                depth++;
              }
            }
            return best;
          }

          function styleCambiarFondoButton(container) {
            var items = container.querySelectorAll('button, label, a, [role="button"], [role="menuitem"]');
            var target = null;
            for (var i = 0; i < items.length; i++) {
              var candidate = items[i];
              if (candidate.id === BTN_ID) continue;
              var t = norm(candidate.textContent);
              if (t.indexOf('cambiar fondo') !== -1 || t.indexOf('cambiar imagen') !== -1) {
                target = candidate;
                break;
              }
            }
            if (!target) return;
            if (target.getAttribute('data-nacho-bg-styled') === 'true') return;
            target.setAttribute('data-nacho-bg-styled', 'true');

            target.style.setProperty('background', BG_GRADIENT, 'important');
            target.style.setProperty('background-color', '#7F61D5', 'important');
            target.style.setProperty('color', '#FFFFFF', 'important');
            target.style.setProperty('text-shadow', '0 1px 3px rgba(0, 0, 0, 0.5)', 'important');
            target.style.setProperty('border', '1px solid rgba(255, 255, 255, 0.25)', 'important');
            target.style.setProperty('box-shadow', '0 3px 10px rgba(89, 72, 230, 0.38)', 'important');
            target.style.setProperty('font-weight', '700', 'important');

            target.addEventListener('click', function() {
              if (window.AndroidUpdaterBridge && typeof window.AndroidUpdaterBridge.markBackgroundPickerOpen === 'function') {
                window.AndroidUpdaterBridge.markBackgroundPickerOpen();
              }
            }, false);
          }

          function createUpdateButton(container) {
            var btn = document.createElement('button');
            btn.id = BTN_ID;
            btn.type = 'button';
            btn.setAttribute('data-nacho-updater', 'true');

            var siblingBtn = container.querySelector('button');
            var radius = '10px';
            var fontFamily = 'inherit';
            var fontSize = '14px';
            if (siblingBtn) {
              var cs = window.getComputedStyle(siblingBtn);
              if (cs.borderRadius) radius = cs.borderRadius;
              if (cs.fontFamily) fontFamily = cs.fontFamily;
              if (cs.fontSize) fontSize = cs.fontSize;
            }

            var containerCs = window.getComputedStyle(container);
            var hasFlexGap = (containerCs.display === 'flex' || containerCs.display === 'grid') &&
                             containerCs.rowGap && parseFloat(containerCs.rowGap) > 0;

            btn.style.cssText = [
              'width: 100%',
              'box-sizing: border-box',
              'min-height: 40px',
              hasFlexGap ? 'margin-top: 0px' : 'margin-top: 8px',
              'padding: 10px 14px',
              'border: none',
              'border-radius: ' + radius,
              'cursor: pointer',
              'display: flex',
              'align-items: center',
              'justify-content: center',
              'gap: 8px',
              'font-family: ' + fontFamily,
              'font-size: ' + fontSize,
              'font-weight: 700',
              'line-height: 1.2',
              'color: #FFFFFF',
              'background: linear-gradient(135deg, #FF5722 0%, #D84315 100%)',
              'box-shadow: 0 2px 6px rgba(0, 0, 0, 0.25)'
            ].join(';');

            var svgNS = 'http://www.w3.org/2000/svg';
            var svg = document.createElementNS(svgNS, 'svg');
            svg.setAttribute('width', '17');
            svg.setAttribute('height', '17');
            svg.setAttribute('viewBox', '0 0 24 24');
            svg.setAttribute('fill', 'none');
            svg.setAttribute('stroke', 'currentColor');
            svg.setAttribute('stroke-width', '2.4');
            svg.setAttribute('stroke-linecap', 'round');
            svg.setAttribute('stroke-linejoin', 'round');
            svg.setAttribute('aria-hidden', 'true');

            var p1 = document.createElementNS(svgNS, 'path');
            p1.setAttribute('d', 'M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4');
            var p2 = document.createElementNS(svgNS, 'polyline');
            p2.setAttribute('points', '7 10 12 15 17 10');
            var p3 = document.createElementNS(svgNS, 'line');
            p3.setAttribute('x1', '12');
            p3.setAttribute('y1', '15');
            p3.setAttribute('x2', '12');
            p3.setAttribute('y2', '3');
            svg.appendChild(p1);
            svg.appendChild(p2);
            svg.appendChild(p3);

            var label = document.createElement('span');
            label.textContent = VERSION_TEXT;

            btn.appendChild(svg);
            btn.appendChild(label);

            btn.addEventListener('click', function(e) {
              e.preventDefault();
              e.stopPropagation();
              if (window.AndroidUpdaterBridge && typeof window.AndroidUpdaterBridge.openUpdates === 'function') {
                window.AndroidUpdaterBridge.openUpdates();
              }
            });

            return btn;
          }

          function ensureMenuEnhancements() {
            var existing = document.getElementById(BTN_ID);
            var container = findMenuContainer();
            if (!container) return;

            styleCambiarFondoButton(container);

            if (existing && existing.parentElement === container) {
              var span = existing.querySelector('span');
              if (span && span.textContent !== VERSION_TEXT) {
                span.textContent = VERSION_TEXT;
              }
              return;
            }
            if (existing && existing.parentElement) {
              existing.parentElement.removeChild(existing);
            }
            container.appendChild(createUpdateButton(container));
          }

          if (window.__nachoUpdaterMenuInstalled) {
            ensureMenuEnhancements();
            return;
          }
          window.__nachoUpdaterMenuInstalled = true;

          var timer = null;
          function scheduleCheck(delay) {
            if (timer) clearTimeout(timer);
            timer = setTimeout(function() {
              timer = null;
              ensureMenuEnhancements();
            }, delay || 60);
          }

          ensureMenuEnhancements();
          document.addEventListener('click', function() { scheduleCheck(80); }, true);
          if (typeof MutationObserver !== 'undefined' && document.body) {
            var obs = new MutationObserver(function() { scheduleCheck(80); });
            obs.observe(document.body, {
              childList: true,
              subtree: true,
              attributes: true,
              attributeFilter: ['style', 'class', 'hidden']
            });
          }
        })();
    """.trimIndent()
    webView.evaluateJavascript(js, null)
}

@SuppressLint("SetJavaScriptEnabled")
fun createConfiguredWebView(
    context: Context,
    onProgress: (Int, Boolean) -> Unit,
    onStarted: (String?, Boolean) -> Unit,
    onFinished: (String?, Boolean) -> Unit,
    onMainError: (String, String) -> Unit,
    onExternalUrl: (Uri) -> Unit,
    onShowFileChooser: (ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams?) -> Boolean,
    onJsDialog: (JsDialogState) -> Unit,
    onCreatePopup: (Message?) -> Boolean,
    onDownload: (url: String, userAgent: String, contentDisposition: String, mimeType: String) -> Unit,
    onBlobExportReady: (bytes: ByteArray, mimeType: String, fileName: String) -> Unit,
    onWebPermissionRequest: (PermissionRequest) -> Unit,
    onWebPermissionRequestCanceled: (PermissionRequest?) -> Unit = {},
    updateMenuLabel: String = "",
    onOpenUpdates: () -> Unit = {},
    onBackgroundButtonClicked: () -> Unit = {}
): WebView {
    val webView = WebView(context)
    webView.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )
    webView.setBackgroundColor(android.graphics.Color.parseColor("#141C29"))
    webView.isVerticalScrollBarEnabled = true
    webView.isHorizontalScrollBarEnabled = false

    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    cookieManager.setAcceptThirdPartyCookies(webView, true)

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        allowContentAccess = true
        allowFileAccess = false
        useWideViewPort = true
        loadWithOverviewMode = true
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        setSupportMultipleWindows(true)
        javaScriptCanOpenWindowsAutomatically = true
        mediaPlaybackRequiresUserGesture = false
        cacheMode = WebSettings.LOAD_DEFAULT
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        userAgentString = userAgentString
            .replace("; wv)", ")")
            .replace("; wv", "")
    }

    webView.addJavascriptInterface(
        BlobDownloadBridge(onBlobExportReady),
        "AndroidBlobBridge"
    )
    webView.addJavascriptInterface(
        UpdaterMenuBridge(webView, onOpenUpdates, onBackgroundButtonClicked),
        "AndroidUpdaterBridge"
    )

    webView.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            val uri = request?.url ?: return false
            return if (shouldKeepInApp(uri)) {
                false
            } else {
                onExternalUrl(uri)
                true
            }
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            onStarted(url, view?.canGoBack() == true)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            onFinished(url, view?.canGoBack() == true)
            val parsed = url?.toUri()
            if (
                updateMenuLabel.isNotBlank() &&
                parsed?.scheme?.lowercase() == "https" &&
                parsed.host?.lowercase() == TRUSTED_UPDATER_HOST
            ) {
                injectHamburgerUpdateButton(view, updateMenuLabel)
            }
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            if (request?.isForMainFrame == true) {
                val failingUrl = request.url?.toString() ?: APP_HOME_URL
                val description = error?.description?.toString().orEmpty()
                onMainError(description, failingUrl)
            }
        }
    }

    webView.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            onProgress(newProgress, view?.canGoBack() == true)
        }

        override fun onShowFileChooser(
            webView: WebView?,
            filePathCallback: ValueCallback<Array<Uri>>?,
            fileChooserParams: FileChooserParams?
        ): Boolean {
            if (filePathCallback == null) return false
            return onShowFileChooser(filePathCallback, fileChooserParams)
        }

        override fun onJsAlert(
            view: WebView?,
            url: String?,
            message: String?,
            result: JsResult?
        ): Boolean {
            if (result == null) return false
            onJsDialog(JsDialogState.Alert(message.orEmpty(), result))
            return true
        }

        override fun onJsConfirm(
            view: WebView?,
            url: String?,
            message: String?,
            result: JsResult?
        ): Boolean {
            if (result == null) return false
            onJsDialog(JsDialogState.Confirm(message.orEmpty(), result))
            return true
        }

        override fun onJsPrompt(
            view: WebView?,
            url: String?,
            message: String?,
            defaultValue: String?,
            result: JsPromptResult?
        ): Boolean {
            if (result == null) return false
            onJsDialog(
                JsDialogState.Prompt(
                    message = message.orEmpty(),
                    defaultValue = defaultValue.orEmpty(),
                    result = result
                )
            )
            return true
        }

        override fun onCreateWindow(
            view: WebView?,
            isDialog: Boolean,
            isUserGesture: Boolean,
            resultMsg: Message?
        ): Boolean {
            return onCreatePopup(resultMsg)
        }

        override fun onPermissionRequest(request: PermissionRequest?) {
            if (request == null) return
            onWebPermissionRequest(request)
        }

        override fun onPermissionRequestCanceled(request: PermissionRequest?) {
            onWebPermissionRequestCanceled(request)
        }

        override fun getDefaultVideoPoster(): Bitmap {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }
    }

    webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
        onDownload(url, userAgent, contentDisposition, mimeType)
    }

    return webView
}

@SuppressLint("SetJavaScriptEnabled")
fun createPopupWebView(
    context: Context,
    onClose: () -> Unit,
    onExternalUrl: (Uri) -> Unit
): WebView {
    val popup = WebView(context)
    popup.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )
    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    cookieManager.setAcceptThirdPartyCookies(popup, true)

    popup.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        userAgentString = userAgentString
            .replace("; wv)", ")")
            .replace("; wv", "")
    }
    popup.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            val uri = request?.url ?: return false
            return if (shouldKeepInApp(uri)) {
                false
            } else {
                onExternalUrl(uri)
                true
            }
        }
    }
    popup.webChromeClient = object : WebChromeClient() {
        override fun onCloseWindow(window: WebView?) {
            onClose()
        }
    }
    return popup
}

fun shouldKeepInApp(uri: Uri): Boolean {
    val scheme = uri.scheme?.lowercase() ?: return false
    if (scheme != "https" && scheme != "http") return false
    val host = uri.host?.lowercase() ?: return false
    return IN_APP_HOST_SUFFIXES.any { suffix ->
        host == suffix || host.endsWith(".$suffix")
    }
}

fun openExternalUri(
    context: Context,
    uri: Uri,
    onError: () -> Unit
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onError()
    }
}

fun extractMimeTypes(acceptTypes: Array<String>?): Array<String> {
    if (acceptTypes.isNullOrEmpty()) return arrayOf("*/*")
    val parsed = acceptTypes
        .flatMap { it.split(",") }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { token ->
            if (token.startsWith(".")) {
                MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(token.removePrefix("."))
                    ?: "*/*"
            } else {
                token
            }
        }
        .distinct()
    return if (parsed.isEmpty()) arrayOf("*/*") else parsed.toTypedArray()
}

fun isImageOnlyAccept(acceptTypes: Array<String>?): Boolean {
    val mimeTypes = extractMimeTypes(acceptTypes)
    return mimeTypes.isNotEmpty() && mimeTypes.all { it.lowercase().startsWith("image/") }
}

fun createGalleryPickIntent(isMultiple: Boolean, chooserTitle: String): Intent {
    val pickIntent = Intent(Intent.ACTION_PICK).apply {
        setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (isMultiple) {
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
    }
    return Intent.createChooser(pickIntent, chooserTitle)
}

fun extractUrisFromIntent(data: Intent?): List<Uri> {
    if (data == null) return emptyList()
    val result = mutableListOf<Uri>()
    val clipData = data.clipData
    if (clipData != null && clipData.itemCount > 0) {
        for (i in 0 until clipData.itemCount) {
            clipData.getItemAt(i)?.uri?.let { result.add(it) }
        }
    }
    if (result.isEmpty()) {
        data.data?.let { result.add(it) }
    }
    return result
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    cursor.getString(idx)?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
            } else {
                null
            }
        }
    }.getOrNull()
}

private fun resolveDisplayNameExtension(context: Context, uri: Uri): String? {
    val name = resolveDisplayName(context, uri) ?: return null
    val dot = name.lastIndexOf('.')
    if (dot in 1 until name.length - 1) {
        return name.substring(dot + 1)
            .lowercase()
            .filter { it.isLetterOrDigit() }
            .takeIf { it.isNotBlank() }
    }
    return null
}

private fun decodePreviewImageBitmap(context: Context, uri: Uri, maxSidePx: Int = 720): ImageBitmap? {
    return runCatching {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return@runCatching null

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > maxSidePx) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)?.asImageBitmap()
        }
    }.getOrNull()
}

fun stageWebViewUploadPreviews(context: Context, uris: List<Uri>): List<StagedUploadItem> {
    if (uris.isEmpty()) return emptyList()
    val prepared = prepareWebViewUploadUris(context, uris)
    return prepared.mapIndexed { index, stagedUri ->
        val sourceUri = uris.getOrNull(index) ?: stagedUri
        val name = resolveDisplayName(context, sourceUri)
            ?: stagedUri.lastPathSegment?.substringAfterLast('/')
            ?: "imagen_${index + 1}"
        val preview = decodePreviewImageBitmap(context, stagedUri)
        StagedUploadItem(
            uri = stagedUri,
            displayName = name,
            previewBitmap = preview
        )
    }
}

fun stageSuggestedBackground(
    context: Context,
    suggestion: SuggestedBackground
): StagedUploadItem? {
    return runCatching {
        val uploadsDir = File(context.cacheDir, "uploads").apply { mkdirs() }
        val targetFile = File(uploadsDir, "bg_${suggestion.id}_${System.currentTimeMillis()}.jpg")
        val copied = runCatching {
            context.resources.openRawResource(suggestion.drawableRes).use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            targetFile.length() > 0L
        }.getOrDefault(false)

        if (!copied) {
            val bitmap = BitmapFactory.decodeResource(context.resources, suggestion.drawableRes)
                ?: return@runCatching null
            FileOutputStream(targetFile).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)
            }
            bitmap.recycle()
        }

        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, targetFile)
        val preview = decodePreviewImageBitmap(context, contentUri)
        StagedUploadItem(
            uri = contentUri,
            displayName = suggestion.fileName,
            previewBitmap = preview
        )
    }.getOrNull()
}

fun prepareWebViewUploadUris(context: Context, uris: List<Uri>): Array<Uri> {
    if (uris.isEmpty()) return emptyArray()
    val uploadsDir = File(context.cacheDir, "uploads").apply { mkdirs() }
    val cutoffMillis = System.currentTimeMillis() - 60 * 60 * 1000L
    uploadsDir.listFiles()?.forEach { existing ->
        if (existing.lastModified() < cutoffMillis) {
            existing.delete()
        }
    }

    val authority = "${context.packageName}.fileprovider"
    val resolver = context.contentResolver
    val stamp = System.currentTimeMillis()

    return uris.mapIndexed { index, uri ->
        val mimeType = resolver.getType(uri)?.lowercase().orEmpty()
        val isHeic = mimeType == "image/heic" || mimeType == "image/heif"

        val stagedFile = runCatching {
            if (isHeic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val targetFile = File(uploadsDir, "upload_${stamp}_$index.jpg")
                val source = ImageDecoder.createSource(resolver, uri)
                val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxDim = max(info.size.width, info.size.height)
                    if (maxDim > 2048) {
                        val sample = max(1, maxDim / 1600)
                        decoder.setTargetSampleSize(sample)
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                FileOutputStream(targetFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                bitmap.recycle()
                targetFile
            } else {
                val extension = resolveDisplayNameExtension(context, uri)
                    ?: MimeTypeMap.getSingleton()
                        .getExtensionFromMimeType(mimeType)
                        ?.takeIf { it.isNotBlank() }
                    ?: if (mimeType.startsWith("image/") || mimeType.isEmpty()) "jpg" else "bin"
                val targetFile = File(uploadsDir, "upload_${stamp}_$index.$extension")
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching null
                if (targetFile.length() > 0L) targetFile else {
                    targetFile.delete()
                    null
                }
            }
        }.getOrNull()

        if (stagedFile != null) {
            runCatching { FileProvider.getUriForFile(context, authority, stagedFile) }
                .getOrDefault(uri)
        } else {
            uri
        }
    }.toTypedArray()
}

fun handleWebViewDownload(
    context: Context,
    webView: WebView?,
    url: String,
    userAgent: String,
    contentDisposition: String,
    mimeType: String,
    onMessage: (String) -> Unit
) {
    if (url.startsWith("blob:") || url.startsWith("data:")) {
        val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            .ifBlank { "nacho_carros_export" }
        val escapedUrl = url.replace("'", "\\'")
        val escapedMime = mimeType.replace("'", "\\'")
        val escapedName = guessedName.replace("'", "\\'")
        val js = """
            (function() {
                fetch('$escapedUrl')
                    .then(function(res) { return res.blob(); })
                    .then(function(blob) {
                        var reader = new FileReader();
                        reader.onloadend = function() {
                            if (window.AndroidBlobBridge && reader.result) {
                                window.AndroidBlobBridge.onBlobData(reader.result, '$escapedMime', '$escapedName');
                            }
                        };
                        reader.readAsDataURL(blob);
                    })
                    .catch(function() {});
            })();
        """.trimIndent()
        webView?.evaluateJavascript(js, null)
        return
    }

    runCatching {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val request = DownloadManager.Request(url.toUri()).apply {
            setMimeType(mimeType)
            addRequestHeader("User-Agent", userAgent)
            CookieManager.getInstance().getCookie(url)?.let { cookie ->
                addRequestHeader("Cookie", cookie)
            }
            setTitle(fileName)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        onMessage(context.getString(R.string.download_started))
    }.onFailure {
        onMessage(context.getString(R.string.download_failed))
    }
}
