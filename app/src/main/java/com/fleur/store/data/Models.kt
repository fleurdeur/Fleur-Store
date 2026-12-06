package com.fleur.store.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class Repo(
    val id: Long,
    val owner: String,
    val name: String,
    val description: String,
    val topics: List<String>,
    val language: String?,
    val license: String?,
    val sizeKb: Long,
    val updatedAt: String?,
    val pushedAt: String?,
    val stars: Int,
    val forks: Int,
    val watchers: Int,
    val openIssues: Int,
    val archived: Boolean,
    val fork: Boolean,
    val htmlUrl: String,
    val defaultBranch: String,
    val homepage: String?,
    val avatarUrl: String,
) {
    val fullName: String get() = "$owner/$name"
    val tagline: String get() = description.ifBlank { "A project by $owner" }
    val topicLabel: String get() = topics.firstOrNull()?.replace('-', ' ')?.replaceFirstChar { it.uppercase() }
        ?: language ?: "App"

    companion object {
        fun fromJson(o: JSONObject): Repo {
            val owner = o.optJSONObject("owner")?.optString("login").orEmpty()
            val lic = o.optJSONObject("license")
            return Repo(
                id = o.optLong("id"),
                owner = owner,
                name = o.optString("name"),
                description = o.optString("description").takeUnless { it == "null" }.orEmpty(),
                topics = o.optJSONArray("topics").toStringList(),
                language = o.optString("language").takeUnless { it == "null" || it.isBlank() },
                license = lic?.optString("spdx_id")?.takeUnless { it == "null" || it.isBlank() }
                    ?: lic?.optString("name"),
                sizeKb = o.optLong("size"),
                updatedAt = o.optString("updated_at").takeUnless { it == "null" },
                pushedAt = o.optString("pushed_at").takeUnless { it == "null" },
                stars = o.optInt("stargazers_count"),
                forks = o.optInt("forks_count"),
                watchers = o.optInt("subscribers_count", o.optInt("watchers_count")),
                openIssues = o.optInt("open_issues_count"),
                archived = o.optBoolean("archived"),
                fork = o.optBoolean("fork"),
                htmlUrl = o.optString("html_url"),
                defaultBranch = o.optString("default_branch", "main"),
                homepage = o.optString("homepage").takeUnless { it == "null" || it.isBlank() },
                avatarUrl = o.optJSONObject("owner")?.optString("avatar_url").orEmpty(),
            )
        }

        fun fromJsonArray(text: String): List<Repo> = runCatching {
            val array = JSONArray(text)
            (0 until array.length()).map { fromJson(array.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }
}

data class ReleaseAsset(
    val id: Long,
    val name: String,
    val size: Long,
    val downloadCount: Int,
    val url: String,
    val contentType: String,
    val digest: String?,
) {
    val isApk: Boolean get() = name.endsWith(".apk", true) || contentType.contains("android.package")

    companion object {
        fun fromJson(o: JSONObject) = ReleaseAsset(
            id = o.optLong("id"),
            name = o.optString("name"),
            size = o.optLong("size"),
            downloadCount = o.optInt("download_count"),
            url = o.optString("browser_download_url"),
            contentType = o.optString("content_type"),
            digest = o.optString("digest").takeUnless { it == "null" || it.isBlank() },
        )
    }
}

data class Release(
    val id: Long,
    val tagName: String,
    val name: String,
    val body: String,
    val prerelease: Boolean,
    val draft: Boolean,
    val publishedAt: String?,
    val htmlUrl: String,
    val assets: List<ReleaseAsset>,
) {
    val displayName: String get() = name.ifBlank { tagName }
    val apks: List<ReleaseAsset> get() = assets.filter { it.isApk }
    val apkDownloadCount: Int get() = assets.sumOf { it.downloadCount }

    companion object {
        fun fromJson(o: JSONObject): Release {
            val assetsArray = o.optJSONArray("assets")
            val assets = buildList {
                if (assetsArray != null) for (i in 0 until assetsArray.length()) {
                    add(ReleaseAsset.fromJson(assetsArray.getJSONObject(i)))
                }
            }
            return Release(
                id = o.optLong("id"),
                tagName = o.optString("tag_name"),
                name = o.optString("name").takeUnless { it == "null" }.orEmpty(),
                body = o.optString("body").takeUnless { it == "null" }.orEmpty(),
                prerelease = o.optBoolean("prerelease"),
                draft = o.optBoolean("draft"),
                publishedAt = o.optString("published_at").takeUnless { it == "null" },
                htmlUrl = o.optString("html_url"),
                assets = assets,
            )
        }

        fun listFromJson(text: String): List<Release> = runCatching {
            val array = JSONArray(text)
            (0 until array.length()).map { fromJson(array.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }
}

data class GitHubUser(
    val login: String,
    val name: String,
    val bio: String,
    val location: String,
    val company: String,
    val blog: String,
    val followers: Int,
    val following: Int,
    val publicRepos: Int,
    val avatarUrl: String,
    val htmlUrl: String,
) {
    companion object {
        fun fromJson(o: JSONObject) = GitHubUser(
            login = o.optString("login"),
            name = o.optString("name").takeUnless { it == "null" }.orEmpty(),
            bio = o.optString("bio").takeUnless { it == "null" }.orEmpty(),
            location = o.optString("location").takeUnless { it == "null" }.orEmpty(),
            company = o.optString("company").takeUnless { it == "null" }.orEmpty(),
            blog = o.optString("blog").takeUnless { it == "null" }.orEmpty(),
            followers = o.optInt("followers"),
            following = o.optInt("following"),
            publicRepos = o.optInt("public_repos"),
            avatarUrl = o.optString("avatar_url"),
            htmlUrl = o.optString("html_url"),
        )
    }
}

data class Contributor(
    val login: String,
    val avatarUrl: String,
    val contributions: Int,
    val htmlUrl: String,
) {
    companion object {
        fun listFromJson(text: String): List<Contributor> = runCatching {
            val array = JSONArray(text)
            (0 until array.length()).take(12).map {
                val o = array.getJSONObject(it)
                Contributor(
                    login = o.optString("login"),
                    avatarUrl = o.optString("avatar_url"),
                    contributions = o.optInt("contributions"),
                    htmlUrl = o.optString("html_url"),
                )
            }
        }.getOrDefault(emptyList())
    }
}

data class MediaSet(
    val iconUrl: String? = null,
    val screenshots: List<String> = emptyList(),
    val featureUrl: String? = null,
)

data class StoreApp(
    val repo: Repo,
    val releases: List<Release> = emptyList(),
    val media: MediaSet = MediaSet(),
    /** False when the release request was skipped because the API budget was low. */
    val releasesLoaded: Boolean = true,
) {
    val latestStable: Release? get() = releases.filter { !it.prerelease && !it.draft && it.apks.isNotEmpty() }
        .maxByOrNull { it.publishedAt.orEmpty() }
    val latestAny: Release? get() = releases.filter { !it.draft && it.apks.isNotEmpty() }
        .maxByOrNull { it.publishedAt.orEmpty() }
    val latest: Release? get() = latestStable ?: releases.filter { !it.draft }.maxByOrNull { it.publishedAt.orEmpty() }
    val downloadCount: Int get() = releases.sumOf { it.apkDownloadCount }
    val hasInstallableRelease: Boolean get() = releases.any { !it.draft && it.apks.isNotEmpty() }
    val iconUrl: String? get() = media.iconUrl
    val screenshots: List<String> get() = media.screenshots
}

data class StoreSnapshot(
    val apps: List<StoreApp>,
    val rateRemaining: Int?,
    val fromCache: Boolean,
    val rateLimited: Boolean = false,
    val error: String? = null,
)

data class Announcement(
    val id: String,
    val title: String,
    val body: String,
    val severity: String,
    val type: String,
    val publishedAt: String?,
    val expiresAt: String?,
    val pinned: Boolean,
    val repo: String?,
    val link: String?,
    val sequence: Long,
) {
    val isExpired: Boolean
        get() {
            val exp = expiresAt ?: return false
            return runCatching { java.time.Instant.parse(exp).isBefore(java.time.Instant.now()) }.getOrDefault(false)
        }

    companion object {
        fun listFromJson(text: String): List<Announcement> = runCatching {
            val array = JSONArray(text)
            (0 until array.length()).mapNotNull { index ->
                val o = array.optJSONObject(index) ?: return@mapNotNull null
                Announcement(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    body = o.optString("body"),
                    severity = o.optString("severity", "info"),
                    type = o.optString("type", "announcement"),
                    publishedAt = o.optString("publishedAt").takeUnless { it == "null" || it.isBlank() },
                    expiresAt = o.optString("expiresAt").takeUnless { it == "null" || it.isBlank() },
                    pinned = o.optBoolean("pinned"),
                    repo = o.optString("repo").takeUnless { it == "null" || it.isBlank() },
                    link = o.optString("link").takeUnless { it == "null" || it.isBlank() },
                    sequence = o.optLong("sequence"),
                )
            }
        }.getOrDefault(emptyList())
    }
}

data class InstalledRecord(
    val repoFullName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val installedAt: Long,
    val lastLaunchedAt: Long = 0,
    val apkPath: String? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("repo", repoFullName)
        put("packageName", packageName)
        put("versionName", versionName)
        put("versionCode", versionCode)
        put("installedAt", installedAt)
        put("lastLaunchedAt", lastLaunchedAt)
        put("apkPath", apkPath ?: "")
    }

    companion object {
        fun fromJson(o: JSONObject) = InstalledRecord(
            repoFullName = o.optString("repo"),
            packageName = o.optString("packageName"),
            versionName = o.optString("versionName"),
            versionCode = o.optLong("versionCode"),
            installedAt = o.optLong("installedAt"),
            lastLaunchedAt = o.optLong("lastLaunchedAt"),
            apkPath = o.optString("apkPath").takeUnless { it.isBlank() },
        )
    }
}

enum class DownloadStatus { Queued, Downloading, Verifying, Paused, VerifyingInstall, Installing, Completed, Failed, Cancelled }

data class DownloadState(
    val key: String = "",
    val repoFullName: String = "",
    val tagName: String = "",
    val assetName: String = "",
    val packageName: String = "",
    val versionName: String = "",
    val totalBytes: Long = 0,
    val downloadedBytes: Long = 0,
    val status: DownloadStatus = DownloadStatus.Queued,
    val message: String? = null,
    val apkPath: String? = null,
) {
    val progress: Float
        get() = if (totalBytes <= 0) 0f else (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    val isActive: Boolean get() = status in setOf(
        DownloadStatus.Queued, DownloadStatus.Downloading, DownloadStatus.Verifying,
        DownloadStatus.VerifyingInstall, DownloadStatus.Installing,
    )
}

data class UpdateItem(
    val app: StoreApp,
    val installed: InstalledRecord,
    val release: Release,
    val asset: ReleaseAsset?,
)

fun String?.orEmpty(): String = this ?: ""

fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { runCatching { getString(it) }.getOrNull() }
}

/** Best-effort ABI label from an APK asset file name. */
fun abiFromFileName(name: String): String? {
    val lower = name.lowercase(Locale.ROOT)
    return when {
        lower.contains("arm64") || lower.contains("aarch64") || lower.contains("v8a") -> "arm64-v8a"
        lower.contains("armeabi") || lower.contains("armv7") || lower.contains("v7a") -> "armeabi-v7a"
        lower.contains("x86_64") || lower.contains("x64") -> "x86_64"
        lower.contains("x86") -> "x86"
        lower.contains("universal") || lower.contains("foss") || lower.contains("compatible") -> "universal"
        else -> null
    }
}

fun compareVersions(a: String?, b: String?): Int {
    if (a == null && b == null) return 0
    if (a == null) return -1
    if (b == null) return 1
    val clean = { s: String -> s.trim().removePrefix("v").removePrefix("V").split('-', '+').first() }
    val pa = clean(a).split('.').mapNotNull { it.toIntOrNull() }
    val pb = clean(b).split('.').mapNotNull { it.toIntOrNull() }
    for (i in 0 until maxOf(pa.size, pb.size)) {
        val x = pa.getOrElse(i) { 0 }
        val y = pb.getOrElse(i) { 0 }
        if (x != y) return x.compareTo(y)
    }
    return 0
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "—"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1 -> String.format(Locale.US, "%.1f GB", gb)
        mb >= 1 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}

fun formatCount(value: Int): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
    else -> value.toString()
}
