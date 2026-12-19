package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.ElevatedSteel
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SilverChrome
import com.example.updater.AppUpdateConfig
import com.example.updater.AppUpdateUiState
import com.example.updater.AppUpdateViewModel
import com.example.updater.UpdateErrorReason

@Composable
fun SettingsUpdatesDialog(
    updateViewModel: AppUpdateViewModel,
    onDismiss: () -> Unit
) {
    val uiState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        updateViewModel.refreshInstallPermissionState()
    }

    DisposableEffect(lifecycleOwner, updateViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                updateViewModel.refreshInstallPermissionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_dialog"),
            color = MidnightSlate
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = SilverChrome,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = SilverChrome
                        )
                    }
                }

                HorizontalDivider(color = BorderSteel.copy(alpha = 0.6f))

                // Scrollable Settings Body
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Installed App Identity & Version Banner
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = ElevatedSteel,
                        border = BorderStroke(1.dp, BorderSteel.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_app_icon_delorean),
                                contentDescription = stringResource(R.string.app_icon_content_description),
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SilverChrome,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(
                                        R.string.settings_current_version,
                                        updateViewModel.installedVersionName,
                                        updateViewModel.installedVersionCode
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("installed_version_text")
                                )
                            }
                        }
                    }

                    // Mandatory Card: "Actualizaciones de la app"
                    AppUpdatesCard(
                        uiState = uiState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        onCheckUpdate = { updateViewModel.checkForUpdate() },
                        onStartDownload = { release, asset ->
                            updateViewModel.startDownload(release, asset)
                        },
                        onCancelDownload = { updateViewModel.cancelDownload() },
                        onOpenPermissionSettings = {
                            runCatching {
                                unknownSourcesLauncher.launch(
                                    updateViewModel.createUnknownSourcesIntent()
                                )
                            }.onFailure {
                                updateViewModel.reportInstallLaunchFailure()
                            }
                        },
                        onInstallApk = { apkFile ->
                            val installIntent = updateViewModel.createInstallIntent(apkFile)
                            if (installIntent != null) {
                                runCatching {
                                    context.startActivity(installIntent)
                                }.onFailure {
                                    updateViewModel.reportInstallLaunchFailure()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppUpdatesCard(
    uiState: AppUpdateUiState,
    modifier: Modifier = Modifier,
    onCheckUpdate: () -> Unit,
    onStartDownload: (com.example.updater.ReleaseInfo, com.example.updater.ReleaseAsset) -> Unit,
    onCancelDownload: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onInstallApk: (java.io.File) -> Unit
) {
    var sourceExpanded by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .animateContentSize()
            .testTag("app_updates_card"),
        shape = RoundedCornerShape(22.dp),
        color = ElevatedSteel,
        border = BorderStroke(1.dp, BorderSteel.copy(alpha = 0.7f)),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card Title Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RacingOrange.copy(alpha = 0.16f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = RacingOrange,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.update_card_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = SilverChrome,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.update_card_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Single primary action: "Buscar actualización" (no editable fields)
            val isBusy = uiState is AppUpdateUiState.Checking ||
                uiState is AppUpdateUiState.Downloading ||
                uiState is AppUpdateUiState.Validating

            when (uiState) {
                is AppUpdateUiState.Idle,
                is AppUpdateUiState.UpToDate,
                is AppUpdateUiState.Cancelled,
                is AppUpdateUiState.Error -> {
                    when (uiState) {
                        is AppUpdateUiState.UpToDate -> {
                            UpdateStatusBanner(
                                icon = Icons.Rounded.CheckCircle,
                                tint = MaterialTheme.colorScheme.tertiary,
                                message = stringResource(
                                    R.string.update_up_to_date,
                                    uiState.currentVersion
                                ),
                                testTag = "update_up_to_date_banner"
                            )
                        }

                        is AppUpdateUiState.Cancelled -> {
                            UpdateStatusBanner(
                                icon = Icons.Rounded.Refresh,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                message = stringResource(R.string.update_cancelled),
                                testTag = "update_cancelled_banner"
                            )
                        }

                        is AppUpdateUiState.Error -> {
                            UpdateStatusBanner(
                                icon = Icons.Rounded.ErrorOutline,
                                tint = MaterialTheme.colorScheme.error,
                                message = errorMessageFor(uiState.reason),
                                testTag = "update_error_banner"
                            )
                        }

                        else -> Unit
                    }

                    Button(
                        onClick = onCheckUpdate,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("check_update_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RacingOrange)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.update_check_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                is AppUpdateUiState.Checking -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = RacingOrange
                        )
                        Text(
                            text = stringResource(R.string.update_checking),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverChrome
                        )
                    }
                }

                is AppUpdateUiState.UpdateAvailable -> {
                    UpdateStatusBanner(
                        icon = Icons.Rounded.CloudDownload,
                        tint = RacingOrange,
                        title = stringResource(
                            R.string.update_available_title,
                            uiState.release.versionName
                        ),
                        message = stringResource(R.string.update_available_desc),
                        testTag = "update_available_banner"
                    )
                    Button(
                        onClick = { onStartDownload(uiState.release, uiState.asset) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("download_update_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RacingOrange)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.update_download_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                is AppUpdateUiState.Downloading -> {
                    val percent = uiState.progressPercent
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_download_progress_section"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (percent != null) {
                                stringResource(R.string.update_downloading_percent, percent)
                            } else {
                                stringResource(R.string.update_downloading)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverChrome
                        )
                        if (percent != null) {
                            LinearProgressIndicator(
                                progress = { percent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .testTag("update_progress_bar"),
                                color = RacingOrange,
                                trackColor = MidnightSlate
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .testTag("update_progress_bar"),
                                color = RacingOrange,
                                trackColor = MidnightSlate
                            )
                        }
                        OutlinedButton(
                            onClick = onCancelDownload,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("cancel_update_download_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderSteel)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = SilverChrome,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.update_cancel_button),
                                style = MaterialTheme.typography.labelLarge,
                                color = SilverChrome
                            )
                        }
                    }
                }

                is AppUpdateUiState.Validating -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.update_validating),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverChrome
                        )
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = RacingOrange,
                            trackColor = MidnightSlate
                        )
                    }
                }

                is AppUpdateUiState.NeedsInstallPermission -> {
                    UpdateStatusBanner(
                        icon = Icons.Rounded.Security,
                        tint = RacingOrange,
                        title = stringResource(R.string.update_permission_title),
                        message = stringResource(R.string.update_permission_message),
                        testTag = "update_permission_banner"
                    )
                    Button(
                        onClick = onOpenPermissionSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("grant_install_permission_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RacingOrange)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.update_permission_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                is AppUpdateUiState.ReadyToInstall -> {
                    UpdateStatusBanner(
                        icon = Icons.Rounded.InstallMobile,
                        tint = RacingOrange,
                        title = stringResource(R.string.update_ready_title),
                        message = stringResource(
                            R.string.update_available_title,
                            uiState.release.versionName
                        ),
                        testTag = "update_ready_banner"
                    )
                    Button(
                        onClick = { onInstallApk(uiState.apkFile) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("install_update_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RacingOrange)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.update_install_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            HorizontalDivider(color = BorderSteel.copy(alpha = 0.55f))

            // Read-only collapsible dropdown: "Ver origen (solo lectura)" with lock icon
            Column(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = { sourceExpanded = !sourceExpanded },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_update_source_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.update_source_toggle),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (sourceExpanded) {
                            Icons.Rounded.ExpandLess
                        } else {
                            Icons.Rounded.ExpandMore
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(
                    visible = sourceExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("update_source_readonly_panel"),
                        shape = RoundedCornerShape(14.dp),
                        color = MidnightSlate,
                        border = BorderStroke(1.dp, BorderSteel.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.update_source_repo_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = AppUpdateConfig.GITHUB_REPOSITORY,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = SilverChrome,
                                modifier = Modifier.testTag("update_source_repo_text")
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.update_source_url_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = AppUpdateConfig.RELEASES_PAGE_URL,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = SilverChrome.copy(alpha = 0.9f),
                                modifier = Modifier.testTag("update_source_url_text")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    message: String,
    testTag: String,
    title: String? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MidnightSlate.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = SilverChrome,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverChrome.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun errorMessageFor(reason: UpdateErrorReason): String {
    return when (reason) {
        UpdateErrorReason.NETWORK -> stringResource(R.string.update_error_network)
        UpdateErrorReason.NO_RELEASES -> stringResource(R.string.update_no_releases)
        UpdateErrorReason.NO_APK_ASSET -> stringResource(R.string.update_no_apk_asset)
        UpdateErrorReason.INSECURE_URL -> stringResource(R.string.update_error_https)
        UpdateErrorReason.TOO_MANY_REDIRECTS -> stringResource(R.string.update_error_redirects)
        UpdateErrorReason.INVALID_APK -> stringResource(R.string.update_error_invalid_apk)
        UpdateErrorReason.PACKAGE_MISMATCH -> stringResource(R.string.update_error_package_mismatch)
        UpdateErrorReason.INSTALL_LAUNCH_FAILED -> stringResource(R.string.update_error_install_launch)
        UpdateErrorReason.UNKNOWN -> stringResource(R.string.update_error_generic)
    }
}
