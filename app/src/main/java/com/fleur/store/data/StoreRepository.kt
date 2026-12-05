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
    private val readmeCache = ConcurrentHashMap<String, String>()
    private val gate = Semaphore(4)

    suspend fun snapshot(force: Boolean = false): StoreSnapshot = withContext(Dispatchers.IO) {
        val username = settings.settings.value.username
        try {
            val (repos, response) = api.repositories(username, force)
            if (force) {
                releaseCache.clear()
                mediaCache.clear()
                readmeCache.clear()
            }
            val apps = coroutineScope {
                repos.map { repo ->
                    async {
                        gate.withPermit {
                            val releases = releases(repo.fullName, force)
                            StoreApp(repo = repo, releases = releases, media = MediaSet(iconUrl = guessIcon(repo)))
                        }
                    }
                }.awaitAll()
            }.sortedByDescending { it.repo.updatedAt.orEmpty() }
            StoreSnapshot(
                apps = apps,
                rateRemaining = response.rateRemaining,
                fromCache = response.fromCache,
            )
        } catch (e: Exception) {
            StoreSnapshot(
                apps = emptyList(),
                rateRemaining = null,
                fromCache = true,
                error = e.message ?: "Something went wrong while talking to GitHub.",
            )
        }
    }

    suspend fun repo(fullName: String, force: Boolean = false): Repo? {
        val response = api.get("https://api.github.com/repos/$fullName", force = force)
        val body = response.body ?: return null
        return runCatching { Repo.fromJson(org.json.JSONObject(body)) }.getOrNull()
    }

    suspend fun releases(fullName: String, force: Boolean = false): List<Release> {
        if (!force) releaseCache[fullName]?.let { return it }
        val (list, _) = api.releases(fullName, force)
        releaseCache[fullName] = list
        return list
    }

    suspend fun appDetail(repo: Repo, force: Boolean = false): StoreApp = withContext(Dispatchers.IO) {
        val releases = releases(repo.fullName, force)
        val media = media(repo, force)
        val readme = readme(repo, force)
        val shots = if (media.screenshots.isNotEmpty()) media.screenshots else imagesFromMarkdown(readme, repo)
        StoreApp(repo, releases, media.copy(screenshots = shots))
    }

    suspend fun media(repo: Repo, force: Boolean = false): MediaSet {
        if (!force) mediaCache[repo.fullName]?.let { return it }
        val result = discoverMedia(repo, force)
        mediaCache[repo.fullName] = result
        return result
    }

    suspend fun readme(repo: Repo, force: Boolean = false): String? {
        if (!force) readmeCache[repo.fullName]?.let { return it }
        val text = api.readme(repo.fullName, force)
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
                (settings.showNoRelease || app.hasInstallableRelease)
        }
    }

    private suspend fun discoverMedia(repo: Repo, force: Boolean): MediaSet {
        val base = "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}"
        var icon: String? = null
        var feature: String? = null
        val screenshots = mutableListOf<String>()
        val storeEntries = api.contents(repo.fullName, ".store", force)
        storeEntries.forEach { entry ->
            val name = entry.optString("name")
            val type = entry.optString("type")
            val download = entry.optString("download_url").takeUnless { it == "null" || it.isBlank() }
            when {
                type == "file" && name.startsWith("icon", true) -> icon = download ?: "$base/.store/$name"
                type == "file" && (name.startsWith("feature", true) || name.startsWith("hero", true)) ->
                    feature = download ?: "$base/.store/$name"
                type == "dir" && name.equals("screenshots", true) -> Unit
            }
        }
        if (storeEntries.any { it.optString("name").equals("screenshots", true) }) {
            api.contents(repo.fullName, ".store/screenshots", force).forEach { entry ->
                if (entry.optString("type") == "file" && isImageName(entry.optString("name"))) {
                    entry.optString("download_url").takeUnless { it == "null" || it.isBlank() }?.let { screenshots.add(it) }
                }
            }
        }
        if (icon == null || screenshots.isEmpty()) {
            val fastlane = api.contents(repo.fullName, "fastlane/metadata/android/en-US/images", force)
            fastlane.forEach { entry ->
                val name = entry.optString("name")
                val download = entry.optString("download_url").takeUnless { it == "null" || it.isBlank() }
                when {
                    name.equals("icon.png", true) -> icon = download ?: "$base/fastlane/metadata/android/en-US/images/icon.png"
                    name.equals("featureGraphic.png", true) -> feature = download
                }
            }
            if (screenshots.isEmpty()) {
                api.contents(repo.fullName, "fastlane/metadata/android/en-US/images/phoneScreenshots", force)
                    .filter { it.optString("type") == "file" && isImageName(it.optString("name")) }
                    .mapNotNull { it.optString("download_url").takeUnless { u -> u == "null" || u.isBlank() } }
                    .forEach { screenshots.add(it) }
            }
        }
        if (icon == null) icon = guessIcon(repo)
        return MediaSet(icon, screenshots.take(12), feature)
    }

    private fun guessIcon(repo: Repo): String {
        val base = "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}"
        return "$base/.store/icon.png"
    }

    private fun isImageName(name: String): Boolean = listOf(".png", ".jpg", ".jpeg", ".webp")
        .any { name.lowercase().endsWith(it) }

    private fun imagesFromMarkdown(markdown: String?, repo: Repo): List<String> {
        if (markdown.isNullOrBlank()) return emptyList()
        val base = "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}/"
        val regex = Regex("""!\[[^\]]*\]\(([^)\s]+)(?:\s+"[^"]*")?\)""")
        return regex.findAll(markdown)
            .map { it.groupValues[1] }
            .filterNot { url ->
                url.contains("shields.io") || url.contains("badge") || url.contains("badgen") ||
                    url.endsWith(".svg") || url.contains("trendshift") || url.contains("contrib.rocks")
            }
            .map { url ->
                when {
                    url.startsWith("http://") || url.startsWith("https://") -> url
                    url.startsWith("/") -> "https://raw.githubusercontent.com/$url"
                    else -> base + url.removePrefix("./")
                }
            }
            .distinct()
            .take(8)
            .toList()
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