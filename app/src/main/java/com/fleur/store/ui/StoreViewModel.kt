package com.fleur.store.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fleur.store.data.Announcement
import com.fleur.store.data.AppContainer
import com.fleur.store.data.InstalledRecord
import com.fleur.store.data.StoreApp
import com.fleur.store.data.UpdateItem
import com.fleur.store.data.compareVersions
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StoreUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val apps: List<StoreApp> = emptyList(),
    val error: String? = null,
    val rateRemaining: Int? = null,
    val fromCache: Boolean = false,
    val rateLimited: Boolean = false,
)

class StoreViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(StoreUiState())
    val state: StateFlow<StoreUiState> = _state.asStateFlow()

    val library: StateFlow<com.fleur.store.data.LibraryState> = container.library.state

    val downloads: StateFlow<Map<String, com.fleur.store.data.DownloadState>> = container.downloads.states

    private val _announcements = MutableStateFlow<List<Announcement>>(emptyList())
    val announcements: StateFlow<List<Announcement>> = _announcements.asStateFlow()

    private var loadJob: Job? = null
    private var lastRefreshAt = 0L

    init {
        load(force = false)
        loadAnnouncements()
        viewModelScope.launch {
            container.settings.settings
                .map { it.username }
                .distinctUntilChanged()
                .drop(1)
                .collect { load(force = true) }
        }
    }

    fun load(force: Boolean = false) {
        if (loadJob?.isActive == true) return
        _state.update {
            it.copy(
                loading = if (force) it.apps.isEmpty() else it.apps.isEmpty(),
                refreshing = force,
                error = null,
            )
        }
        loadJob = viewModelScope.launch {
            val snapshot = container.repository.snapshot(force)
            _state.update {
                it.copy(
                    loading = false,
                    refreshing = false,
                    apps = snapshot.apps,
                    error = snapshot.error,
                    rateRemaining = snapshot.rateRemaining,
                    fromCache = snapshot.fromCache,
                    rateLimited = snapshot.rateLimited,
                )
            }
        }
    }

    fun refresh() {
        // Pull-to-refresh is still explicit, but a 45 second floor prevents an
        // accidental refresh storm from spending a whole hourly budget or
        // tripping GitHub secondary limits.
        val now = System.currentTimeMillis()
        if (now - lastRefreshAt < 45_000L) return
        lastRefreshAt = now
        load(force = true)
        loadAnnouncements(force = true)
    }

    fun loadAnnouncements(force: Boolean = false) {
        viewModelScope.launch { fetchAnnouncements(force) }
    }

    /**
     * Pull-to-refresh and opening the screen must bypass the one-hour cache so
     * a new post appears immediately. A failed fetch keeps the last good list
     * instead of blanking the screen. Text and images stay outside REST quota.
     */
    suspend fun fetchAnnouncements(force: Boolean = false) {
        val loaded = runCatching { container.repository.announcements(force) }.getOrNull() ?: return
        _announcements.value = loaded
    }

    fun updates(
        apps: List<StoreApp> = _state.value.apps,
        installed: Map<String, InstalledRecord>,
        includePrerelease: Boolean,
        skipped: Map<String, String>,
    ): List<UpdateItem> = installed.values.mapNotNull { record ->
        val app = apps.firstOrNull { it.repo.fullName == record.repoFullName } ?: return@mapNotNull null
        val latest = app.releases
            .filter { !it.draft && it.apks.isNotEmpty() }
            .filter { includePrerelease || !it.prerelease }
            .maxByOrNull { it.publishedAt.orEmpty() } ?: return@mapNotNull null
        if (latest.tagName == skipped[record.repoFullName]) return@mapNotNull null
        if (compareVersions(latest.tagName, record.versionName) <= 0) return@mapNotNull null
        UpdateItem(app, record, latest, recommendedAsset(latest))
    }

    fun visibleApps(apps: List<StoreApp>): List<StoreApp> = container.repository.visibleApps(apps)

    fun installUpdate(item: UpdateItem) {
        val asset = item.asset ?: return
        container.downloads.start(
            repoFullName = item.app.repo.fullName,
            packageName = item.installed.packageName,
            release = item.release,
            asset = asset,
            versionName = item.release.tagName,
        )
    }

    fun canInstall(): Boolean = container.installer.canInstall()

    fun openPackage(packageName: String) = container.installer.launch(packageName)

    fun addSearch(query: String) = container.library.addSearch(query)

    fun clearSearchHistory() = container.library.clearSearchHistory()

    fun skipVersion(repo: String, version: String) = container.library.skipVersion(repo, version)

    fun setHidden(repo: String, hidden: Boolean) = container.library.hide(repo, hidden)

    fun toggleFavorite(repo: String) = container.library.toggleFavorite(repo)
    fun toggleWishlist(repo: String) = container.library.toggleWishlist(repo)
}