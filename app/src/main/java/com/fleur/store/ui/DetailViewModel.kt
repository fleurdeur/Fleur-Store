package com.fleur.store.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fleur.store.data.AppContainer
import com.fleur.store.data.DownloadState
import com.fleur.store.data.LibraryState
import com.fleur.store.data.Release
import com.fleur.store.data.ReleaseAsset
import com.fleur.store.data.StoreApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailUiState(
    val loading: Boolean = true,
    val app: StoreApp? = null,
    val readme: String? = null,
    val error: String? = null,
    val starred: Boolean? = null,
    val starBusy: Boolean = false,
)

class DetailViewModel(
    private val container: AppContainer,
    private val owner: String,
    private val repoName: String,
) : ViewModel() {
    val fullName = "$owner/$repoName"

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()
    val downloads: StateFlow<Map<String, DownloadState>> = container.downloads.states
    val library: StateFlow<LibraryState> = container.library.state

    init { load(force = false) }

    fun load(force: Boolean = false) {
        _state.update { it.copy(loading = it.app == null, error = null) }
        viewModelScope.launch {
            runCatching {
                container.library.recordViewed(fullName)
                val repo = container.repository.repo(fullName, force)
                    ?: error("This repository could not be found.")
                val detail = container.repository.appDetail(repo, force)
                val readme = container.repository.readme(repo, force)
                val starred = if (container.tokens.hasToken()) container.repository.isStarred(fullName) else null
                _state.value = DetailUiState(loading = false, app = detail, readme = readme, starred = starred)
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message ?: "Could not load this app.") }
            }
        }
    }

    fun install(release: Release, asset: ReleaseAsset, packageName: String = "") {
        container.downloads.start(
            repoFullName = fullName,
            packageName = packageName,
            release = release,
            asset = asset,
            versionName = release.tagName,
        )
    }

    fun pause() = container.downloads.pause(fullName)

    fun cancel() = container.downloads.cancel(fullName)

    fun open(packageName: String) {
        container.library.touchLaunch(fullName)
        container.installer.launch(packageName)
    }

    fun canInstall(): Boolean = container.installer.canInstall()

    fun toggleStar() {
        val current = _state.value.starred ?: false
        _state.update { it.copy(starBusy = true) }
        viewModelScope.launch {
            runCatching { container.repository.setStar(fullName, !current) }
                .onSuccess { _state.update { s -> s.copy(starred = !current, starBusy = false) } }
                .onFailure { _state.update { s -> s.copy(starBusy = false) } }
        }
    }

    fun currentDownload(): DownloadState? = container.downloads.stateFor(fullName)

    fun isInstalled(packageName: String): Boolean = container.installer.isInstalled(packageName)

    fun toggleFavorite() = container.library.toggleFavorite(fullName)

    fun toggleWishlist() = container.library.toggleWishlist(fullName)

    fun hide() = container.library.hide(fullName)

    fun minSdk(packageName: String): Int? = runCatching {
        container.appContext.packageManager.getPackageInfo(packageName, 0).applicationInfo?.minSdkVersion
    }.getOrNull()

    fun hasToken(): Boolean = container.tokens.hasToken()
}