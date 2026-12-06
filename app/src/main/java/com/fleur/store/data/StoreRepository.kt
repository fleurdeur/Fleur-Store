package com.fleur.store.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class StoreRepository(
    private val context: Context,
    private val api: GitHubApi,
    private val settings: SettingsStore,
    private val library: LibraryStore,
) {
    private val releaseCache = ConcurrentHashMap<String, List<Release>>()
    private val mediaCache = ConcurrentHashMap<String, MediaSet>()
    private val mediaFull = ConcurrentHashMap.newKeySet<String>()
    private val readmeCache = ConcurrentHashMap<String, String>()
    private val repoCache = ConcurrentHashMap<String, Repo>()
    private val repoUpdatedAt = ConcurrentHashMap<String, String>()
    private val gate = Semaphore(3)
    private var mediaOwner: String? = null

    suspend fun snapshot(force: Boolean = false): StoreSnapshot = withContext(Dispatchers.IO) {
        val username = settings.settings.value.username
        try {
            // Free endpoint: learn the real remaining budget before spending it.
            val rate = runCatching { api.syncBudget() }.getOrNull()
            val authenticated = rate?.authenticated == true
            val remaining = rate?.remaining ?: 0
            val (repos, response) = api.repositories(username, force)
            // Every repository costs one release request. With an anonymous
            // 60/hour bucket that cannot cover a large catalogue without
            // exhausting the reserve, so load the freshest entries first and
            // leave the rest discoverable with an unknown release state.
            val releaseBudget = if (authenticated) repos.size else (remaining - 8).coerceIn(0, 18)
            repos.forEach { repoCache[it.fullName] = it }
            if (mediaOwner != username) {
                mediaCache.clear()
                readmeCache.clear()
                mediaOwner = username
            }
            val apps = coroutineScope {
                repos.mapIndexed { position, repo ->
                    async {
                        gate.withPermit {
                            // One failure (for example a repo with no releases)
                            // should never blank the whole catalogue. On pull to
                            // refresh only repos whose metadata changed need a
                            // release round trip; unchanged entries stay cached.
                            val refreshReleases = force && (
                                releaseCache[repo.fullName] == null ||
                                    repoUpdatedAt[repo.fullName] != repo.updatedAt.orEmpty()
                                )
                            val cachedReleases = releaseCache[repo.fullName]
                            val releaseResult = if (position < releaseBudget || cachedReleases != null) {
                                runCatching { releases(repo.fullName, refreshReleases) }
                            } else {
                                null
                            }
                            val list = releaseResult?.getOrNull() ?: cachedReleases.orEmpty()
                            val loaded = releaseResult?.isSuccess == true || cachedReleases != null
                            // Home only needs README art; screenshots are
                            // discovered on the detail screen to save one API
                            // request per repository during the initial load.
                            val media = runCatching { media(repo, force, full = false) }.getOrDefault(MediaSet())
                            repoUpdatedAt[repo.fullName] = repo.updatedAt.orEmpty()
                            StoreApp(repo = repo, releases = list, media = media, releasesLoaded = loaded)
                        }
                    }
                }.awaitAll()
            }.sortedByDescending { it.repo.updatedAt.orEmpty() }
            StoreSnapshot(
                apps = apps,
                rateRemaining = response.rateRemaining,
                fromCache = response.fromCache,
                rateLimited = response.rateLimited || api.isThrottled(),
            )
        } catch (e: Exception) {
            StoreSnapshot(
                apps = emptyList(),
                rateRemaining = null,
                fromCache = true,
                rateLimited = (e as? ApiException)?.status == 403,
                error = e.message ?: "Something went wrong while talking to GitHub.",
            )
        }
    }

    suspend fun repo(fullName: String, force: Boolean = false): Repo? {
        if (!force) repoCache[fullName]?.let { return it }
        val response = api.get("https://api.github.com/repos/$fullName", force = force)
        val body = response.body ?: return null
        return runCatching { Repo.fromJson(org.json.JSONObject(body)) }
            .getOrNull()
            ?.also { repoCache[fullName] = it }
    }

    suspend fun rateStatus(force: Boolean = false): RateSnapshot? = api.syncBudget(force)

    fun isTokenRejected(): Boolean = api.isTokenRejected()

    fun isThrottled(): Boolean = api.isThrottled()

    /** True when GitHub asked for a pause after a burst of requests. */
    fun isSecondaryLimited(): Boolean = api.isSecondaryLimited()

    suspend fun releases(fullName: String, force: Boolean = false): List<Release> {
        if (!force) releaseCache[fullName]?.let { return it }
        val (list, _) = api.releases(fullName, force)
        releaseCache[fullName] = list
        return list
    }

    suspend fun appDetail(repo: Repo, force: Boolean = false): StoreApp = withContext(Dispatchers.IO) {
        val releases = releases(repo.fullName, force)
        val media = media(repo, force)
        StoreApp(repo, releases, media, releasesLoaded = true)
    }

    suspend fun media(repo: Repo, force: Boolean = false, full: Boolean = true): MediaSet {
        // Images change rarely. Keep this in memory for the session and in Room
        // for 24 hours, so browsing and pull-to-refresh do not spend API calls
        // rediscovering the same tree. A lightweight README-only result is not
        // reused when the detail screen asks for the full screenshot set.
        val cached = mediaCache[repo.fullName]
        if (cached != null && (!full || mediaFull.contains(repo.fullName))) return cached
        val result = discoverMedia(repo, force, includeTree = full)
        mediaCache[repo.fullName] = result
        if (full) mediaFull.add(repo.fullName)
        return result
    }

    suspend fun readme(repo: Repo, force: Boolean = false): String? {
        if (!force) readmeCache[repo.fullName]?.let { return it }
        val text = api.readmeRaw(repo.fullName, repo.defaultBranch, force)
        if (text != null) readmeCache[repo.fullName] = text
        return text
    }

    suspend fun profile(): GitHubUser? {
        val username = settings.settings.value.username
        return api.user(username).first
    }

    suspend fun contributors(fullName: String): List<Contributor> = api.contributors(fullName)

    suspend fun setStar(fullName: String, starred: Boolean): Boolean = api.setStar(fullName, starred)

    suspend fun isStarred(fullName: String): Boolean? = api.isStarred(fullName)

    suspend fun announcements(force: Boolean = false): List<Announcement> {
        val url = "https://raw.githubusercontent.com/fleurdeur/store-announcements/main/announcements.json"
        val response = api.get(url, accept = "application/json", force = force)
        val body = response.body ?: return emptyList()
        return Announcement.listFromJson(body).filterNot { it.isExpired }.sortedWith(
            compareByDescending<Announcement> { it.pinned }.thenByDescending { it.sequence },
        )
    }

    fun visibleApps(apps: List<StoreApp>, settings: AppSettings = this.settings.settings.value): List<StoreApp> {
        val hidden = library.value.hidden
        return apps.filter { app ->
            val repo = app.repo
            repo.fullName !in hidden &&
                (settings.showForks || !repo.fork) &&
                (settings.showArchived || !repo.archived) &&
                (settings.showNoRelease || app.hasInstallableRelease || !app.releasesLoaded)
        }
    }

    private suspend fun discoverMedia(repo: Repo, force: Boolean, includeTree: Boolean): MediaSet {
        val readme = readme(repo, force)
        val tree = if (includeTree) runCatching {
            api.tree(repo.fullName, repo.defaultBranch, force)
        }.getOrDefault(emptyList()) else emptyList()
        return MediaDiscovery.discover(repo, readme, tree)
    }

    suspend fun cacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        releaseCache.clear()
        mediaCache.clear()
        readmeCache.clear()
        context.cacheDir.deleteRecursively()
        context.cacheDir.mkdirs()
        api.clearHttpCache()
    }
}