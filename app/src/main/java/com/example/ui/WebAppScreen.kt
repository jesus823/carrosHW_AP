package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SilverChrome
import com.example.updater.AppUpdateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BACKGROUND_PICK_WINDOW_MS = 60_000L

private class PendingImageSourceRequest(
    val isImageOnly: Boolean,
    val isMultiple: Boolean,
    val mimeTypes: Array<String>,
    val isBackgroundPick: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebAppScreen(
    viewModel: WebAppViewModel = viewModel(),
    updateViewModel: AppUpdateViewModel = viewModel(),
    onLoadingStateChanged: ((progress: Int, isInitialLoading: Boolean, hasError: Boolean) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showSettingsDialog by remember { mutableStateOf(false) }

    var mainWebView by remember { mutableStateOf<WebView?>(null) }
    var popupWebView by remember { mutableStateOf<WebView?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingImageSourceRequest by remember { mutableStateOf<PendingImageSourceRequest?>(null) }
    var lastFileChooserRequest by remember { mutableStateOf<PendingImageSourceRequest?>(null) }
    var pendingUploadConfirmation by remember { mutableStateOf<List<StagedUploadItem>?>(null) }
    var pendingBlobSave by remember { mutableStateOf<PendingBlobSave?>(null) }
    var pendingWebPermissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }
    var lastBackgroundClickAtMillis by remember { mutableStateOf(0L) }
    val currentPendingFileCallback by rememberUpdatedState(pendingFileCallback)
    val currentPendingWebPermission by rememberUpdatedState(pendingWebPermissionRequest)

    LaunchedEffect(uiState.loadingProgress, uiState.isInitialLoading, uiState.errorState) {
        onLoadingStateChanged?.invoke(
            uiState.loadingProgress,
            uiState.isInitialLoading,
            uiState.errorState != null
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val request = pendingWebPermissionRequest
        pendingWebPermissionRequest = null
        if (request != null) {
            if (granted && request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) {
                request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
            } else {
                request.deny()
                if (!granted) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.camera_permission_denied)
                        )
                    }
                }
            }
        }
    }

    fun cancelPendingFileUpload() {
        pendingImageSourceRequest = null
        pendingUploadConfirmation = null
        lastFileChooserRequest = null
        lastBackgroundClickAtMillis = 0L
        pendingFileCallback?.onReceiveValue(null)
        pendingFileCallback = null
    }

    fun deliverPickedUris(uris: List<Uri>) {
        if (pendingFileCallback == null) return
        if (uris.isEmpty()) {
            cancelPendingFileUpload()
            return
        }
        coroutineScope.launch {
            val staged = withContext(Dispatchers.IO) {
                stageWebViewUploadPreviews(context, uris)
            }
            if (staged.isEmpty()) {
                cancelPendingFileUpload()
            } else {
                pendingUploadConfirmation = staged
            }
        }
    }

    val singleImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        deliverPickedUris(listOfNotNull(uri))
    }

    val multipleImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        deliverPickedUris(uris)
    }

    val singleFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        deliverPickedUris(listOfNotNull(uri))
    }

    val multipleFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        deliverPickedUris(uris)
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        deliverPickedUris(extractUrisFromIntent(result.data))
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { targetUri ->
        val pending = pendingBlobSave
        pendingBlobSave = null
        if (targetUri != null && pending != null) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(targetUri)?.use { out ->
                            out.write(pending.bytes)
                        }
                    }.isSuccess
                }
                val msg = context.getString(
                    if (saved) R.string.download_saved else R.string.download_failed
                )
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.reloadRequests.collect {
            mainWebView?.let { wv ->
                val target = uiState.errorState?.failingUrl ?: wv.url ?: uiState.homeUrl
                wv.loadUrl(target)
            }
        }
    }

    BackHandler(enabled = popupWebView != null || uiState.canGoBack) {
        val activePopup = popupWebView
        if (activePopup != null) {
            if (activePopup.canGoBack()) {
                activePopup.goBack()
            } else {
                activePopup.destroy()
                popupWebView = null
            }
        } else {
            mainWebView?.let { wv ->
                if (wv.canGoBack()) {
                    wv.goBack()
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, mainWebView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mainWebView?.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    if (currentPendingFileCallback == null && currentPendingWebPermission == null) {
                        mainWebView?.onPause()
                    }
                    CookieManager.getInstance().flush()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingImageSourceRequest = null
            pendingUploadConfirmation = null
            lastFileChooserRequest = null
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            pendingWebPermissionRequest?.deny()
            pendingWebPermissionRequest = null
            popupWebView?.destroy()
            popupWebView = null
            mainWebView?.destroy()
            mainWebView = null
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets.safeDrawing.union(WindowInsets.ime),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("main_webview"),
                factory = { ctx ->
                    createConfiguredWebView(
                        context = ctx,
                        onProgress = { progress, canGoBack ->
                            viewModel.onProgressChanged(progress, canGoBack)
                        },
                        onStarted = { url, canGoBack ->
                            viewModel.onPageStarted(url, canGoBack)
                        },
                        onFinished = { url, canGoBack ->
                            viewModel.onPageFinished(url, canGoBack)
                        },
                        onMainError = { description, failingUrl ->
                            viewModel.onMainFrameError(description, failingUrl)
                        },
                        onExternalUrl = { uri ->
                            openExternalUri(ctx, uri) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        ctx.getString(R.string.external_link_error)
                                    )
                                }
                            }
                        },
                        onShowFileChooser = { callback, params ->
                            pendingUploadConfirmation = null
                            pendingFileCallback?.onReceiveValue(null)
                            pendingFileCallback = callback
                            val acceptTypes = params?.acceptTypes
                            val mimeTypes = extractMimeTypes(acceptTypes)
                            val isImageOnly = isImageOnlyAccept(acceptTypes)
                            val isMultiple =
                                params?.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE
                            val now = System.currentTimeMillis()
                            val isBackgroundPick = lastBackgroundClickAtMillis > 0L &&
                                (now - lastBackgroundClickAtMillis) <= BACKGROUND_PICK_WINDOW_MS
                            val request = PendingImageSourceRequest(
                                isImageOnly = isImageOnly,
                                isMultiple = isMultiple,
                                mimeTypes = mimeTypes,
                                isBackgroundPick = isBackgroundPick
                            )
                            lastFileChooserRequest = request
                            if (isImageOnly || isBackgroundPick) {
                                pendingImageSourceRequest = request
                                true
                            } else {
                                val launched = runCatching {
                                    if (isMultiple) {
                                        multipleFilesLauncher.launch(mimeTypes)
                                    } else {
                                        singleFileLauncher.launch(mimeTypes)
                                    }
                                }.isSuccess
                                if (!launched) {
                                    cancelPendingFileUpload()
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            ctx.getString(R.string.file_chooser_error)
                                        )
                                    }
                                }
                                launched
                            }
                        },
                        onJsDialog = { dialogState ->
                            viewModel.showJsDialog(dialogState)
                        },
                        onCreatePopup = { resultMsg ->
                            val popup = createPopupWebView(
                                context = ctx,
                                onClose = {
                                    popupWebView?.destroy()
                                    popupWebView = null
                                },
                                onExternalUrl = { uri ->
                                    openExternalUri(ctx, uri) {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(
                                                ctx.getString(R.string.external_link_error)
                                            )
                                        }
                                    }
                                }
                            )
                            popupWebView = popup
                            val transport = resultMsg?.obj as? WebView.WebViewTransport
                            transport?.webView = popup
                            resultMsg?.sendToTarget()
                            true
                        },
                        onDownload = { url, userAgent, contentDisposition, mimeType ->
                            handleWebViewDownload(
                                context = ctx,
                                webView = mainWebView,
                                url = url,
                                userAgent = userAgent,
                                contentDisposition = contentDisposition,
                                mimeType = mimeType,
                                onMessage = { message ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(message)
                                    }
                                }
                            )
                        },
                        onBlobExportReady = { bytes, _, fileName ->
                            coroutineScope.launch(Dispatchers.Main) {
                                pendingBlobSave = PendingBlobSave(bytes, fileName)
                                createDocumentLauncher.launch(fileName)
                            }
                        },
                        onWebPermissionRequest = { request ->
                            val isTrustedOrigin = request.origin?.let { shouldKeepInApp(it) } == true
                            val wantsCamera =
                                request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
                            if (!isTrustedOrigin || !wantsCamera) {
                                request.deny()
                            } else {
                                val hasCameraPermission = ContextCompat.checkSelfPermission(
                                    ctx,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCameraPermission) {
                                    request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
                                } else {
                                    pendingWebPermissionRequest?.deny()
                                    pendingWebPermissionRequest = request
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                        },
                        onWebPermissionRequestCanceled = { canceled ->
                            if (canceled != null && pendingWebPermissionRequest === canceled) {
                                pendingWebPermissionRequest = null
                            }
                        },
                        updateMenuLabel = ctx.getString(
                            R.string.update_menu_item_label,
                            BuildConfig.VERSION_NAME
                        ),
                        onOpenUpdates = {
                            showSettingsDialog = true
                        },
                        onBackgroundButtonClicked = {
                            lastBackgroundClickAtMillis = System.currentTimeMillis()
                        }
                    ).also { webView ->
                        mainWebView = webView
                        webView.loadUrl(uiState.homeUrl)
                    }
                },
                update = { webView ->
                    viewModel.updateCanGoBack(webView.canGoBack())
                }
            )

            if (uiState.loadingProgress in 1..99 && !uiState.isInitialLoading && uiState.errorState == null) {
                LinearProgressIndicator(
                    progress = { uiState.loadingProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.TopCenter)
                        .testTag("web_loading_progress"),
                    color = RacingOrange,
                    trackColor = MidnightSlate.copy(alpha = 0.25f)
                )
            }

            AnimatedVisibility(
                visible = uiState.errorState != null,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180))
            ) {
                uiState.errorState?.let { error ->
                    ErrorRecoveryView(
                        errorState = error,
                        onRetry = { viewModel.clearErrorAndRetry() },
                        onOpenInBrowser = {
                            openExternalUri(context, error.failingUrl.toUri()) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.external_link_error)
                                    )
                                }
                            }
                        }
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .align(Alignment.BottomStart)
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth * 0.19f)
                        .width(maxWidth * 0.115f)
                        .height(30.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianVoid.copy(alpha = 0.62f),
                        border = BorderStroke(0.75.dp, BorderSteel.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("app_version_badge")
                    ) {
                        Text(
                            text = stringResource(
                                R.string.app_version_badge_format,
                                BuildConfig.VERSION_NAME
                            ),
                            color = SilverChrome,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 12.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }

    popupWebView?.let { activePopup ->
        Dialog(
            onDismissRequest = {
                activePopup.destroy()
                popupWebView = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime)),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MidnightSlate)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = SilverChrome,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                        IconButton(
                            onClick = {
                                activePopup.destroy()
                                popupWebView = null
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_popup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = SilverChrome
                            )
                        }
                    }
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { activePopup }
                    )
                }
            }
        }
    }

    uiState.jsDialog?.let { dialog ->
        JsNativeDialog(
            dialog = dialog,
            onDismiss = { viewModel.dismissJsDialog() }
        )
    }

    pendingImageSourceRequest?.let { request ->
        ImageSourcePickerSheet(
            showSuggestedBackgrounds = request.isBackgroundPick,
            onDismiss = {
                cancelPendingFileUpload()
            },
            onPickSuggestedBackground = { suggestion ->
                pendingImageSourceRequest = null
                coroutineScope.launch {
                    val staged = withContext(Dispatchers.IO) {
                        stageSuggestedBackground(context, suggestion)
                    }
                    if (staged == null) {
                        cancelPendingFileUpload()
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.file_chooser_error)
                        )
                    } else {
                        pendingUploadConfirmation = listOf(staged)
                    }
                }
            },
            onPickAllFiles = {
                pendingImageSourceRequest = null
                val allTypes = arrayOf("*/*")
                val launched = runCatching {
                    if (request.isMultiple) {
                        multipleFilesLauncher.launch(allTypes)
                    } else {
                        singleFileLauncher.launch(allTypes)
                    }
                }.isSuccess
                if (!launched) {
                    cancelPendingFileUpload()
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.file_chooser_error)
                        )
                    }
                }
            },
            onPickGallery = {
                pendingImageSourceRequest = null
                val galleryIntent = createGalleryPickIntent(
                    isMultiple = request.isMultiple,
                    chooserTitle = context.getString(R.string.picker_gallery_chooser_title)
                )
                val launched = runCatching {
                    galleryPickerLauncher.launch(galleryIntent)
                }.isSuccess
                if (!launched) {
                    val fallbackLaunched = runCatching {
                        if (request.isMultiple) {
                            multipleFilesLauncher.launch(request.mimeTypes)
                        } else {
                            singleFileLauncher.launch(request.mimeTypes)
                        }
                    }.isSuccess
                    if (!fallbackLaunched) {
                        cancelPendingFileUpload()
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.file_chooser_error)
                            )
                        }
                    }
                }
            },
            onPickGooglePhotos = {
                pendingImageSourceRequest = null
                val mediaRequest = PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
                val launched = runCatching {
                    if (request.isMultiple) {
                        multipleImagesLauncher.launch(mediaRequest)
                    } else {
                        singleImageLauncher.launch(mediaRequest)
                    }
                }.isSuccess
                if (!launched) {
                    cancelPendingFileUpload()
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.file_chooser_error)
                        )
                    }
                }
            }
        )
    }

    pendingUploadConfirmation?.let { items ->
        UploadConfirmationDialog(
            items = items,
            onConfirm = {
                val callback = pendingFileCallback
                pendingFileCallback = null
                pendingUploadConfirmation = null
                lastFileChooserRequest = null
                lastBackgroundClickAtMillis = 0L
                callback?.onReceiveValue(items.map { it.uri }.toTypedArray())
            },
            onChangeSelection = {
                pendingUploadConfirmation = null
                val prevRequest = lastFileChooserRequest
                if (prevRequest == null) {
                    cancelPendingFileUpload()
                } else if (prevRequest.isImageOnly || prevRequest.isBackgroundPick) {
                    pendingImageSourceRequest = prevRequest
                } else {
                    val launched = runCatching {
                        if (prevRequest.isMultiple) {
                            multipleFilesLauncher.launch(prevRequest.mimeTypes)
                        } else {
                            singleFileLauncher.launch(prevRequest.mimeTypes)
                        }
                    }.isSuccess
                    if (!launched) {
                        cancelPendingFileUpload()
                    }
                }
            },
            onDismiss = {
                cancelPendingFileUpload()
            }
        )
    }

    if (showSettingsDialog) {
        SettingsUpdatesDialog(
            updateViewModel = updateViewModel,
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun UploadConfirmationDialog(
    items: List<StagedUploadItem>,
    onConfirm: () -> Unit,
    onChangeSelection: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 440.dp)
                .testTag("upload_confirmation_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (items.size > 1) {
                            stringResource(R.string.upload_confirm_title_multiple, items.size)
                        } else {
                            stringResource(R.string.upload_confirm_title)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_upload_confirm_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.upload_confirm_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (items.size == 1) {
                    val single = items.first()
                    UploadPreviewItemCard(
                        item = single,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 280.dp)
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(items, key = { it.uri.toString() }) { item ->
                            UploadPreviewItemCard(
                                item = item,
                                modifier = Modifier
                                    .width(200.dp)
                                    .height(210.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_upload_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RacingOrange)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (items.size > 1) {
                            stringResource(R.string.upload_confirm_action_multiple, items.size)
                        } else {
                            stringResource(R.string.upload_confirm_action)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onChangeSelection,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("change_upload_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.upload_change_action),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("cancel_upload_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadPreviewItemCard(
    item: StagedUploadItem,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MidnightSlate.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                if (item.previewBitmap != null) {
                    Image(
                        bitmap = item.previewBitmap,
                        contentDescription = item.displayName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.InsertDriveFile,
                        contentDescription = item.displayName,
                        tint = RacingOrange,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImageSourcePickerSheet(
    showSuggestedBackgrounds: Boolean,
    onDismiss: () -> Unit,
    onPickSuggestedBackground: (SuggestedBackground) -> Unit,
    onPickAllFiles: () -> Unit,
    onPickGallery: () -> Unit,
    onPickGooglePhotos: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("image_source_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showSuggestedBackgrounds) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = RacingOrange,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.bg_suggestions_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = stringResource(R.string.bg_suggestions_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("suggested_backgrounds_row")
                ) {
                    items(SUGGESTED_BACKGROUNDS, key = { it.id }) { suggestion ->
                        SuggestedBackgroundCard(
                            suggestion = suggestion,
                            onClick = { onPickSuggestedBackground(suggestion) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                HorizontalDivider(color = BorderSteel.copy(alpha = 0.45f))
                Text(
                    text = stringResource(R.string.bg_attach_own_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            } else {
                Text(
                    text = stringResource(R.string.picker_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.picker_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            ImageSourceOptionCard(
                icon = Icons.Rounded.FolderOpen,
                title = stringResource(R.string.picker_all_files_title),
                subtitle = stringResource(R.string.picker_all_files_desc),
                accentTint = RacingOrange,
                testTag = "pick_all_files_option",
                onClick = onPickAllFiles
            )
            ImageSourceOptionCard(
                icon = Icons.Rounded.PhotoLibrary,
                title = stringResource(R.string.picker_gallery_title),
                subtitle = stringResource(R.string.picker_gallery_desc),
                accentTint = MaterialTheme.colorScheme.primary,
                testTag = "pick_gallery_option",
                onClick = onPickGallery
            )
            ImageSourceOptionCard(
                icon = Icons.Rounded.Cloud,
                title = stringResource(R.string.picker_photos_title),
                subtitle = stringResource(R.string.picker_photos_desc),
                accentTint = MaterialTheme.colorScheme.secondary,
                testTag = "pick_google_photos_option",
                onClick = onPickGooglePhotos
            )
        }
    }
}

@Composable
private fun SuggestedBackgroundCard(
    suggestion: SuggestedBackground,
    onClick: () -> Unit
) {
    val label = stringResource(suggestion.titleRes)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianVoid,
        border = BorderStroke(1.dp, BorderSteel.copy(alpha = 0.7f)),
        tonalElevation = 2.dp,
        modifier = Modifier
            .width(106.dp)
            .height(152.dp)
            .testTag("bg_suggestion_${suggestion.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = suggestion.drawableRes),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                ObsidianVoid.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SilverChrome,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun ImageSourceOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentTint.copy(alpha = 0.14f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorRecoveryView(
    errorState: WebErrorState,
    onRetry: () -> Unit,
    onOpenInBrowser: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(80.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (errorState.isOffline) {
                            Icons.Rounded.WifiOff
                        } else {
                            Icons.Rounded.CloudOff
                        },
                        contentDescription = null,
                        tint = RacingOrange,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(
                    if (errorState.isOffline) R.string.offline_title else R.string.error_title
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(
                    if (errorState.isOffline) R.string.offline_message else R.string.error_message
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("retry_button"),
                colors = ButtonDefaults.buttonColors(containerColor = RacingOrange)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_retry),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onOpenInBrowser,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_browser_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_open_browser),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun JsNativeDialog(
    dialog: JsDialogState,
    onDismiss: () -> Unit
) {
    var promptInput by remember(dialog) {
        mutableStateOf(if (dialog is JsDialogState.Prompt) dialog.defaultValue else "")
    }

    AlertDialog(
        onDismissRequest = {
            when (dialog) {
                is JsDialogState.Alert -> dialog.result.confirm()
                is JsDialogState.Confirm -> dialog.result.cancel()
                is JsDialogState.Prompt -> dialog.result.cancel()
            }
            onDismiss()
        },
        title = {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column {
                Text(
                    text = dialog.message,
                    style = MaterialTheme.typography.bodyLarge
                )
                if (dialog is JsDialogState.Prompt) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("js_prompt_input")
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when (dialog) {
                        is JsDialogState.Alert -> dialog.result.confirm()
                        is JsDialogState.Confirm -> dialog.result.confirm()
                        is JsDialogState.Prompt -> dialog.result.confirm(promptInput)
                    }
                    onDismiss()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("js_dialog_confirm")
            ) {
                Text(stringResource(R.string.action_accept))
            }
        },
        dismissButton = {
            if (dialog !is JsDialogState.Alert) {
                TextButton(
                    onClick = {
                        when (dialog) {
                            is JsDialogState.Confirm -> dialog.result.cancel()
                            is JsDialogState.Prompt -> dialog.result.cancel()
                            is JsDialogState.Alert -> dialog.result.confirm()
                        }
                        onDismiss()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("js_dialog_cancel")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    )
}
