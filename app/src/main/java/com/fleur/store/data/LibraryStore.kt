package com.fleur.store.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class LibraryState(
    val favorites: Set<String> = emptySet(),
    val wishlist: Set<String> = emptySet(),
    val hidden: Set<String> = emptySet(),
    val pinned: Set<String> = emptySet(),
    val installed: Map<String, InstalledRecord> = emptyMap(),
    val recentlyViewed: List<String> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val notes: Map<String, String> = emptyMap(),
    val skippedVersions: Map<String, String> = emptyMap(),
    val mutedAnnouncementRepos: Set<String> = emptySet(),
    val pendingUpdateCount: Int = 0,
)

class LibraryStore(context: Context) {
    private val prefs = context.getSharedPreferences("fleur_library", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    val value: LibraryState get() = _state.value

    fun toggleFavorite(repo: String) = mutate { it.copy(favorites = it.favorites.toggle(repo)) }
    fun toggleWishlist(repo: String) = mutate { it.copy(wishlist = it.wishlist.toggle(repo)) }
    fun togglePinned(repo: String) = mutate { it.copy(pinned = it.pinned.toggle(repo)) }
    fun hide(repo: String, hidden: Boolean = true) = mutate {
        it.copy(hidden = if (hidden) it.hidden + repo else it.hidden - repo)
    }

    fun markInstalled(record: InstalledRecord) = mutate {
        it.copy(installed = it.installed + (record.repoFullName to record))
    }

    fun markUninstalled(repo: String) = mutate { it.copy(installed = it.installed - repo) }

    fun touchLaunch(repo: String) = mutate {
        val record = it.installed[repo] ?: return@mutate it
        it.copy(installed = it.installed + (repo to record.copy(lastLaunchedAt = System.currentTimeMillis())))
    }

    fun recordViewed(repo: String) = mutate {
        it.copy(recentlyViewed = (listOf(repo) + it.recentlyViewed.filterNot { r -> r == repo }).take(24))
    }

    fun addSearch(query: String) {
        val q = query.trim()
        if (q.isBlank()) return
        mutate { it.copy(searchHistory = (listOf(q) + it.searchHistory.filterNot { h -> h.equals(q, true) }).take(12)) }
    }

    fun clearSearchHistory() = mutate { it.copy(searchHistory = emptyList()) }

    fun setNote(repo: String, note: String) = mutate {
        it.copy(notes = if (note.isBlank()) it.notes - repo else it.notes + (repo to note))
    }

    fun skipVersion(repo: String, version: String?) = mutate {
        it.copy(skippedVersions = it.skippedVersions + (repo to (version ?: "")))
    }

    fun muteAnnouncements(repo: String, muted: Boolean) = mutate {
        it.copy(mutedAnnouncementRepos = if (muted) it.mutedAnnouncementRepos + repo else it.mutedAnnouncementRepos - repo)
    }

    fun setPendingUpdateCount(count: Int) = mutate { it.copy(pendingUpdateCount = count) }

    fun reset() {
        prefs.edit().clear().apply()
        _state.value = LibraryState()
    }

    private fun mutate(transform: (LibraryState) -> LibraryState) {
        val next = transform(_state.value)
        prefs.edit()
            .putStringSet("favorites", next.favorites)
            .putStringSet("wishlist", next.wishlist)
            .putStringSet("hidden", next.hidden)
            .putStringSet("pinned", next.pinned)
            .putString("installed", JSONObject().apply {
                next.installed.forEach { (key, value) -> put(key, value.toJson()) }
            }.toString())
            .putString("recentlyViewed", JSONArray(next.recentlyViewed).toString())
            .putString("searchHistory", JSONArray(next.searchHistory).toString())
            .putString("notes", JSONObject(next.notes as Map<*, *>).toString())
            .putString("skippedVersions", JSONObject(next.skippedVersions as Map<*, *>).toString())
            .putStringSet("mutedAnnouncementRepos", next.mutedAnnouncementRepos)
            .putInt("pendingUpdateCount", next.pendingUpdateCount)
            .apply()
        _state.value = next
    }

    private fun load(): LibraryState {
        val strings = { key: String -> prefs.getStringSet(key, emptySet()) ?: emptySet() }
        val installed = runCatching {
            val obj = JSONObject(prefs.getString("installed", "{}") ?: "{}")
            obj.keys().asSequence().associateWith { InstalledRecord.fromJson(obj.getJSONObject(it)) }
        }.getOrDefault(emptyMap())
        return LibraryState(
            favorites = strings("favorites"),
            wishlist = strings("wishlist"),
            hidden = strings("hidden"),
            pinned = strings("pinned"),
            installed = installed,
            recentlyViewed = jsonList(prefs.getString("recentlyViewed", "[]")),
            searchHistory = jsonList(prefs.getString("searchHistory", "[]")),
            notes = jsonMap(prefs.getString("notes", "{}")),
            skippedVersions = jsonMap(prefs.getString("skippedVersions", "{}")),
            mutedAnnouncementRepos = strings("mutedAnnouncementRepos"),
            pendingUpdateCount = prefs.getInt("pendingUpdateCount", 0),
        )
    }

    private fun jsonList(raw: String?): List<String> = runCatching {
        val array = JSONArray(raw ?: "[]")
        (0 until array.length()).mapNotNull { array.optString(it).takeIf { s -> s.isNotBlank() } }
    }.getOrDefault(emptyList())

    private fun jsonMap(raw: String?): Map<String, String> = runCatching {
        val obj = JSONObject(raw ?: "{}")
        obj.keys().asSequence().associateWith { obj.optString(it) }
    }.getOrDefault(emptyMap())

    private fun Set<String>.toggle(value: String): Set<String> =
        if (contains(value)) this - value else this + value
}