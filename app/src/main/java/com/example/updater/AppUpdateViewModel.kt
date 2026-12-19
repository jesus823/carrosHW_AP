package com.example.updater

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(val currentVersion: String) : AppUpdateUiState
    data class UpdateAvailable(val release: ReleaseInfo, val asset: ReleaseAsset) : AppUpdateUiState
    data class Downloading(val release: ReleaseInfo, val progressPercent: Int?) : AppUpdateUiState
    data class Validating(val release: ReleaseInfo) : AppUpdateUiState
    data class NeedsInstallPermission(val release: ReleaseInfo, val apkFile: File) : AppUpdateUiState
    data class ReadyToInstall(val release: ReleaseInfo, val apkFile: File) : AppUpdateUiState
    data object Cancelled : AppUpdateUiState
    data class Error(val reason: UpdateErrorReason) : AppUpdateUiState
}

class AppUpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val updateManager = AppUpdateManager(application.applicationContext)

    private val _uiState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    val installedVersionName: String = BuildConfig.VERSION_NAME
    val installedVersionCode: Int = BuildConfig.VERSION_CODE

    private var activeJob: Job? = null
    private val cancelFlag = AtomicBoolean(false)

    fun checkForUpdate() {
        val currentState = _uiState.value
        if (currentState is AppUpdateUiState.Checking ||
            currentState is AppUpdateUiState.Downloading ||
            currentState is AppUpdateUiState.Validating
        ) {
            return
        }

        activeJob?.cancel()
        _uiState.value = AppUpdateUiState.Checking

        activeJob = viewModelScope.launch {
            try {
                val release = updateManager.fetchLatestRelease()
                if (!AppUpdateEngine.isNewerVersion(installedVersionName, release.versionName)) {
                    _uiState.value = AppUpdateUiState.UpToDate(installedVersionName)
                    return@launch
                }
                val asset = release.apkAsset
                if (asset == null) {
                    _uiState.value = AppUpdateUiState.Error(UpdateErrorReason.NO_APK_ASSET)
                    return@launch
                }
                _uiState.value = AppUpdateUiState.UpdateAvailable(release = release, asset = asset)
            } catch (_: CancellationException) {
                _uiState.value = AppUpdateUiState.Idle
            } catch (e: AppUpdateException) {
                _uiState.value = AppUpdateUiState.Error(e.reason)
            } catch (_: Exception) {
                _uiState.value = AppUpdateUiState.Error(UpdateErrorReason.UNKNOWN)
            }
        }
    }

    fun startDownload(release: ReleaseInfo, asset: ReleaseAsset) {
        activeJob?.cancel()
        cancelFlag.set(false)
        _uiState.value = AppUpdateUiState.Downloading(release = release, progressPercent = 0)

        activeJob = viewModelScope.launch {
            try {
                val apkFile = updateManager.downloadAndVerifyApk(
                    asset = asset,
                    onProgress = { percent ->
                        if (percent == 100) {
                            _uiState.value = AppUpdateUiState.Validating(release = release)
                        } else {
                            _uiState.value = AppUpdateUiState.Downloading(
                                release = release,
                                progressPercent = percent
                            )
                        }
                    },
                    isCancelled = { cancelFlag.get() }
                )

                if (updateManager.canRequestPackageInstalls()) {
                    _uiState.value = AppUpdateUiState.ReadyToInstall(release = release, apkFile = apkFile)
                } else {
                    _uiState.value = AppUpdateUiState.NeedsInstallPermission(
                        release = release,
                        apkFile = apkFile
                    )
                }
            } catch (_: CancellationException) {
                _uiState.value = AppUpdateUiState.Cancelled
            } catch (e: AppUpdateException) {
                _uiState.value = AppUpdateUiState.Error(e.reason)
            } catch (_: Exception) {
                _uiState.value = AppUpdateUiState.Error(UpdateErrorReason.UNKNOWN)
            }
        }
    }

    fun cancelDownload() {
        cancelFlag.set(true)
        activeJob?.cancel()
        activeJob = null
        _uiState.value = AppUpdateUiState.Cancelled
    }

    fun refreshInstallPermissionState() {
        val state = _uiState.value
        if (state is AppUpdateUiState.NeedsInstallPermission &&
            updateManager.canRequestPackageInstalls()
        ) {
            _uiState.value = AppUpdateUiState.ReadyToInstall(
                release = state.release,
                apkFile = state.apkFile
            )
        }
    }

    fun createUnknownSourcesIntent(): Intent {
        return updateManager.buildUnknownSourcesSettingsIntent()
    }

    fun createInstallIntent(apkFile: File): Intent? {
        return runCatching {
            updateManager.buildInstallIntent(apkFile)
        }.onFailure {
            _uiState.value = AppUpdateUiState.Error(UpdateErrorReason.INSTALL_LAUNCH_FAILED)
        }.getOrNull()
    }

    fun reportInstallLaunchFailure() {
        _uiState.value = AppUpdateUiState.Error(UpdateErrorReason.INSTALL_LAUNCH_FAILED)
    }

    override fun onCleared() {
        cancelFlag.set(true)
        activeJob?.cancel()
        super.onCleared()
    }
}
