package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.webkit.JsPromptResult
import android.webkit.JsResult
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

const val APP_HOME_URL = "https://nachocarroshwbd.vercel.app/"

data class WebErrorState(
    val isOffline: Boolean,
    val description: String,
    val failingUrl: String
)

sealed interface JsDialogState {
    val message: String

    data class Alert(
        override val message: String,
        val result: JsResult
    ) : JsDialogState

    data class Confirm(
        override val message: String,
        val result: JsResult
    ) : JsDialogState

    data class Prompt(
        override val message: String,
        val defaultValue: String,
        val result: JsPromptResult
    ) : JsDialogState
}

data class WebAppUiState(
    val homeUrl: String = APP_HOME_URL,
    val currentUrl: String = APP_HOME_URL,
    val isInitialLoading: Boolean = true,
    val loadingProgress: Int = 0,
    val canGoBack: Boolean = false,
    val errorState: WebErrorState? = null,
    val jsDialog: JsDialogState? = null,
    val isNetworkConnected: Boolean = true
)

class WebAppViewModel(application: Application) : AndroidViewModel(application) {

    private val connectivityManager =
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _uiState = MutableStateFlow(
        WebAppUiState(isNetworkConnected = checkCurrentConnectivity())
    )
    val uiState: StateFlow<WebAppUiState> = _uiState.asStateFlow()

    private val _reloadRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val reloadRequests: SharedFlow<Unit> = _reloadRequests.asSharedFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val hadError = _uiState.value.errorState != null
            _uiState.update { it.copy(isNetworkConnected = true) }
            if (hadError) {
                _reloadRequests.tryEmit(Unit)
            }
        }

        override fun onLost(network: Network) {
            _uiState.update { it.copy(isNetworkConnected = checkCurrentConnectivity()) }
        }
    }

    init {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(request, networkCallback)
        }
    }

    fun onProgressChanged(progress: Int, canGoBack: Boolean) {
        _uiState.update { current ->
            current.copy(
                loadingProgress = progress,
                canGoBack = canGoBack,
                isInitialLoading = if (progress >= 90) false else current.isInitialLoading
            )
        }
    }

    fun onPageStarted(url: String?, canGoBack: Boolean) {
        _uiState.update {
            it.copy(
                currentUrl = url ?: it.currentUrl,
                canGoBack = canGoBack,
                errorState = null
            )
        }
    }

    fun onPageFinished(url: String?, canGoBack: Boolean) {
        _uiState.update {
            it.copy(
                currentUrl = url ?: it.currentUrl,
                canGoBack = canGoBack,
                isInitialLoading = false,
                loadingProgress = 100
            )
        }
    }

    fun onMainFrameError(description: String, failingUrl: String) {
        val online = checkCurrentConnectivity()
        _uiState.update {
            it.copy(
                isInitialLoading = false,
                isNetworkConnected = online,
                errorState = WebErrorState(
                    isOffline = !online,
                    description = description,
                    failingUrl = failingUrl
                )
            )
        }
    }

    fun clearErrorAndRetry() {
        _uiState.update {
            it.copy(
                errorState = null,
                loadingProgress = 5,
                isNetworkConnected = checkCurrentConnectivity()
            )
        }
        _reloadRequests.tryEmit(Unit)
    }

    fun updateCanGoBack(canGoBack: Boolean) {
        _uiState.update { it.copy(canGoBack = canGoBack) }
    }

    fun showJsDialog(dialog: JsDialogState) {
        _uiState.update { it.copy(jsDialog = dialog) }
    }

    fun dismissJsDialog() {
        _uiState.update { it.copy(jsDialog = null) }
    }

    private fun checkCurrentConnectivity(): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCleared() {
        super.onCleared()
        runCatching {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }
}
