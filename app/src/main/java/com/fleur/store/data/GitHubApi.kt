package com.fleur.store.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(
    message: String,
    val status: Int = 0,
    val rateReset: Long = 0,
) : IOException(message)

data class ApiResponse(
    val body: String?,
    val etag: String?,
    val status: Int,
    val notModified: Boolean = false,
    val fromCache: Boolean = false,
    val rateRemaining: Int? = null,
    val rateReset: Long? = null,
)

/**
 * Small GitHub REST client with a conditional-request cache backed by Room.
 * A 304 response reuses the cached body and does not consume the hourly quota.
 */
class GitHubApi(
    private val cacheDao: CacheDao,
    private val tokenProvider: () -> String?,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun get(
        url: String,
        accept: String = "application/vnd.github+json",
        force: Boolean = false,
    ): ApiResponse = withContext(Dispatchers.IO) {
        val cached = cacheDao.get(url)
        val token = tokenProvider()?.trim()?.takeUnless { it.isBlank() }
        val builder = Request.Builder()
            .url(url)
            .header("Accept", accept)
            .header("User-Agent", "FleurStore/1.0 (Android)")
            .header("X-GitHub-Api-Version", "2022-11-28")
        if (!force && cached?.etag != null) builder.header("If-None-Match", cached.etag)
        token?.let { builder.header("Authorization", "Bearer $it") }

        try {
            client.newCall(builder.build()).execute().use { response ->
                val remaining = response.header("X-RateLimit-Remaining")?.toIntOrNull()
                val reset = response.header("X-RateLimit-Reset")?.toLongOrNull() ?: 0L
                val etag = response.header("ETag")
                when {
                    response.code == 304 && cached != null ->
                        ApiResponse(cached.body, cached.etag, 304, notModified = true, fromCache = true, remaining, reset)
                    response.isSuccessful -> {
                        val body = response.body?.string().orEmpty()
                        cacheDao.put(CacheEntry(url, etag, body, System.currentTimeMillis()))
                        ApiResponse(body, etag, response.code, rateRemaining = remaining, rateReset = reset)
                    }
                    response.code == 404 -> ApiResponse(null, null, 404, rateRemaining = remaining, rateReset = reset)
                    response.code == 401 || response.code == 403 -> {
                        if (remaining == 0) {
                            throw ApiException("GitHub rate limit reached. It resets at the top of the hour.", response.code, reset)
                        }
                        cached?.let {
                            ApiResponse(it.body, it.etag, response.code, fromCache = true, rateRemaining = remaining, rateReset = reset)
                        } ?: throw ApiException(
                            if (response.code == 401) "GitHub rejected the token. Check it in Settings." else "GitHub returned ${response.code}.",
                            response.code, reset,
                        )
                    }
                    else -> cached?.let {
                        ApiResponse(it.body, it.etag, 200, fromCache = true, rateRemaining = remaining, rateReset = reset)
                    } ?: throw ApiException("GitHub returned ${response.code}.", response.code, reset)
                }
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            cached?.let {
                return@withContext ApiResponse(it.body, it.etag, 200, fromCache = true)
            }
            throw ApiException("Can't reach GitHub. Check your connection and try again.")
        }
    }

    suspend fun repositories(user: String, force: Boolean = false): Pair<List<Repo>, ApiResponse> {
        val clean = user.trim().trimStart('@')
        val url = "https://api.github.com/users/$clean/repos?per_page=100&type=owner&sort=updated"
        val response = get(url, force = force)
        return Repo.fromJsonArray(response.body.orEmpty()) to response
    }

    suspend fun user(user: String, force: Boolean = false): Pair<GitHubUser?, ApiResponse> {
        val response = get("https://api.github.com/users/${user.trim()}", force = force)
        val body = response.body ?: return null to response
        return runCatching { GitHubUser.fromJson(JSONObject(body)) }.getOrNull() to response
    }

    suspend fun releases(fullName: String, force: Boolean = false): Pair<List<Release>, ApiResponse> {
        val response = get("https://api.github.com/repos/$fullName/releases?per_page=30", force = force)
        return Release.listFromJson(response.body.orEmpty()) to response
    }

    suspend fun readme(fullName: String, force: Boolean = false): String? {
        val url = "https://api.github.com/repos/$fullName/readme"
        val response = get(url, accept = "application/vnd.github.raw+json", force = force)
        return response.body?.takeIf { it.isNotBlank() && !it.trimStart().startsWith("{") }
    }

    suspend fun contents(fullName: String, path: String, force: Boolean = false): List<JSONObject> {
        val clean = path.trim('/')
        val response = get("https://api.github.com/repos/$fullName/contents/$clean", force = force)
        val body = response.body ?: return emptyList()
        return runCatching {
            val array = JSONArray(body)
            (0 until array.length()).mapNotNull { array.optJSONObject(it) }
        }.getOrDefault(emptyList())
    }

    suspend fun contributors(fullName: String): List<Contributor> {
        val response = get("https://api.github.com/repos/$fullName/contributors?per_page=12")
        return Contributor.listFromJson(response.body.orEmpty())
    }

    suspend fun setStar(fullName: String, starred: Boolean): Boolean = withContext(Dispatchers.IO) {
        val token = tokenProvider()?.trim()?.takeUnless { it.isBlank() }
            ?: throw ApiException("Sign in with a GitHub token to star repositories.", 401)
        val request = Request.Builder()
            .url("https://api.github.com/user/starred/$fullName")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "FleurStore/1.0 (Android)")
            .method(if (starred) "PUT" else "DELETE", "".toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw ApiException("GitHub returned ${response.code} while updating the star.", response.code)
        }
        starred
    }

    suspend fun clearHttpCache() {
        cacheDao.clear()
    }

    suspend fun isStarred(fullName: String): Boolean? {
        val token = tokenProvider()?.trim()?.takeUnless { it.isBlank() } ?: return null
        return withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("https://api.github.com/user/starred/$fullName")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "FleurStore/1.0 (Android)")
                .build()
            runCatching { client.newCall(request).execute().use { it.code == 204 } }.getOrNull()
        }
    }
}