package com.fleur.store.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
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
    val rateLimited: Boolean = false,
    val rateRemaining: Int? = null,
    val rateReset: Long? = null,
)

data class RateSnapshot(
    val limit: Int,
    val remaining: Int,
    val resetAt: Long,
    val authenticated: Boolean,
    val tokenPresent: Boolean,
)

/**
 * GitHub REST client with a long-lived, conditional-request cache backed by Room.
 *
 * A 304 is cheap in bandwidth but still counts against the hourly REST quota, so
 * requests are also gated by [ApiBudget]. Cached data is served without touching
 * the network while it is fresh, and again as a fallback when the budget is low.
 */
class GitHubApi(
    private val cacheDao: CacheDao,
    private val tokenProvider: () -> String?,
    private val budget: ApiBudget,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    // GitHub's secondary limit is triggered by bursts, not just the hourly
    // counter. Two in-flight requests plus a small global gap keep the app far
    // below the documented guidance while still feeling responsive.
    private val apiGate = Semaphore(2)
    private val paceLock = Mutex()
    private var nextRequestAt = 0L
    private val inFlight = java.util.concurrent.ConcurrentHashMap<String, Deferred<ApiResponse>>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncLock = Mutex()
    private var lastSyncAt = 0L
    @Volatile private var tokenRejected = false
    @Volatile private var lastTokenSeen: String? = null
@Volatile private var secondaryUntil = 0L

    fun isTokenRejected(): Boolean = tokenRejected

    fun isThrottled(): Boolean = System.currentTimeMillis() < budget.blockedUntil()

    /** True while GitHub has asked this client to slow down after a burst. */
    fun isSecondaryLimited(): Boolean = System.currentTimeMillis() < secondaryUntil

    suspend fun get(
        url: String,
        accept: String = "application/vnd.github+json",
        force: Boolean = false,
        ttlMs: Long? = null,
    ): ApiResponse = withContext(Dispatchers.IO) {
        // Coalesce identical requests. Home, detail and the update worker can ask
        // for the same release/README at the same time; that must cost one call.
        val key = url + "|" + accept + "|" + force + "|" + (ttlMs ?: 0L)
        // create lazily and publish atomically, otherwise two coroutines can
        // both see an empty map and send the same request twice.
        val job = scope.async(start = CoroutineStart.LAZY) { fetch(url, accept, force, ttlMs) }
        val existing = inFlight.putIfAbsent(key, job)
        if (existing != null) {
            job.cancel()
            return@withContext existing.await()
        }
        job.start()
        try {
            job.await()
        } finally {
            inFlight.remove(key, job)
        }
    }

    private suspend fun fetch(
        url: String,
        accept: String = "application/vnd.github+json",
        force: Boolean = false,
        ttlMs: Long? = null,
        allowToken: Boolean = true,
    ): ApiResponse = withContext(Dispatchers.IO) {
        val cached = cacheDao.get(url)
        val rawToken = tokenProvider()?.trim()?.takeUnless { it.isBlank() }
        if (rawToken != lastTokenSeen) {
            lastTokenSeen = rawToken
            tokenRejected = false
        }
        val token = rawToken?.takeIf { allowToken && !tokenRejected }
        val authenticated = token != null
        val isApi = url.startsWith("https://api.github.com/")
        val maxAge = ttlMs ?: ttlFor(url)

        // Serve fresh cache without a network round trip. This is the single
        // biggest quota saver: opening the same app repeatedly costs nothing.
        if (!force && cached != null && System.currentTimeMillis() - cached.fetchedAt < maxAge) {
            return@withContext ApiResponse(
                body = cached.body,
                etag = cached.etag,
                status = 200,
                fromCache = true,
                rateRemaining = if (isApi) budget.remaining() else null,
                rateReset = if (isApi) budget.resetAt() else null,
            )
        }

        if (isApi && !budget.spend(authenticated)) {
            cached?.let {
                return@withContext ApiResponse(
                    body = it.body,
                    etag = it.etag,
                    status = 200,
                    fromCache = true,
                    rateLimited = true,
                    rateRemaining = budget.remaining(),
                    rateReset = budget.resetAt(),
                )
            }
            throw ApiException(
                if (authenticated) {
                    "GitHub asked Fleur Store to rest its API budget. Cached data will be used until the limit resets."
                } else {
                    "GitHub's hourly API budget is nearly used up. Fleur Store paused requests so you are not rate limited. Add a token in Settings for 5,000 calls per hour."
                },
                403,
                budget.resetAt(),
            )
        }

        val builder = Request.Builder()
            .url(url)
            .header("Accept", accept)
            .header("User-Agent", "FleurStore/1.0.4 (Android)")
        if (isApi) {
            builder.header("X-GitHub-Api-Version", "2022-11-28")
            token?.let { builder.header("Authorization", "Bearer $it") }
        }
        if (!force && cached?.etag != null) builder.header("If-None-Match", cached.etag)

        try {
            val request = builder.build()
            val response = if (isApi) {
                apiGate.withPermit {
                    // If GitHub still reports the anonymous bucket, slow down even
                    // though a token exists. That usually means it was rejected or
                    // lacks access, and bursting would only make it worse.
                    pace(authenticated && budget.serverLimit() != 60)
                    client.newCall(request).execute()
                }
            } else {
                client.newCall(request).execute()
            }
            response.use { response ->
                val remaining = response.header("X-RateLimit-Remaining")?.toIntOrNull()
                val reset = response.header("X-RateLimit-Reset")?.toLongOrNull() ?: 0L
                val retryAfter = response.header("Retry-After")?.toLongOrNull()
                val etag = response.header("ETag")
                val limit = response.header("X-RateLimit-Limit")?.toIntOrNull() ?: 0
                if (isApi) budget.observe(remaining, reset, authenticated, limit)

                when {
                    response.code == 304 && cached == null -> {
                        // The cache was cleared while this conditional request was
                        // in flight. Fetch once more without If-None-Match.
                        return@withContext get(url, accept, force = true, ttlMs = maxAge)
                    }

                    response.code == 304 && cached != null -> ApiResponse(
                        body = cached.body,
                        etag = cached.etag,
                        status = 304,
                        notModified = true,
                        fromCache = true,
                        rateRemaining = remaining,
                        rateReset = reset,
                    )

                    response.isSuccessful -> {
                        val body = response.body?.string().orEmpty()
                        cacheDao.put(CacheEntry(url, etag, body, System.currentTimeMillis()))
                        ApiResponse(body, etag, response.code, rateRemaining = remaining, rateReset = reset)
                    }

                    response.code == 404 -> ApiResponse(
                        body = null,
                        etag = null,
                        status = 404,
                        rateRemaining = remaining,
                        rateReset = reset,
                    )

                    response.code == 401 -> {
                        tokenRejected = true
                        if (allowToken && rawToken != null) {
                            // Fall back once to an anonymous request so a revoked
                            // token does not turn the whole store into an error.
                            return@withContext fetch(url, accept, true, maxAge, allowToken = false)
                        }
                        throw ApiException(
                            "GitHub rejected the saved token. Re-enter it in Settings; Fleur Store is using anonymous requests until then.",
                            401,
                            reset,
                        )
                    }

                    response.code == 403 || response.code == 429 -> {
                        val errorBody = runCatching { response.body?.string().orEmpty() }.getOrDefault("")
                        val secondary = response.code == 403 &&
                            (remaining == null || remaining > 0) &&
                            (retryAfter != null ||
                                errorBody.contains("secondary", ignoreCase = true) ||
                                errorBody.contains("abuse", ignoreCase = true))
                        val primary = !secondary && (remaining == 0 || response.code == 429)
                        if (secondary || primary) {
                            // A secondary block is measured in seconds. Using the
                            // primary window reset here would keep the app offline
                            // for up to an hour after a short abuse cooldown.
                            val wait = retryAfter ?: if (secondary) 60L else {
                                (reset - System.currentTimeMillis() / 1000L).coerceAtLeast(60L)
                            }
                            if (isApi) budget.block(wait, remaining, reset)
                            if (secondary) secondaryUntil = System.currentTimeMillis() + (wait + 300L) * 1000L
                            cached?.let {
                                return@use ApiResponse(
                                    body = it.body,
                                    etag = it.etag,
                                    status = 200,
                                    fromCache = true,
                                    rateLimited = true,
                                    rateRemaining = remaining,
                                    rateReset = reset,
                                )
                            }
                            throw ApiException(
                                if (secondary) {
                                    "GitHub briefly paused burst requests. Fleur Store is spacing calls more gently and will retry in about " + wait + " seconds."
                                } else {
                                    "GitHub's hourly API budget is used up. Fleur Store is showing cached data until the window resets."
                                },
                                response.code,
                                reset,
                            )
                        }
                        cached?.let {
                            ApiResponse(it.body, it.etag, response.code, fromCache = true, rateRemaining = remaining, rateReset = reset)
                        } ?: throw ApiException(
                            "GitHub returned " + response.code + ".",
                            response.code,
                            reset,
                        )
                    }

                    else -> cached?.let {
                        ApiResponse(it.body, it.etag, 200, fromCache = true, rateRemaining = remaining, rateReset = reset)
                    } ?: throw ApiException("GitHub returned " + response.code + ".", response.code, reset)
                }
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            cached?.let {
                return@withContext ApiResponse(
                    body = it.body,
                    etag = it.etag,
                    status = 200,
                    fromCache = true,
                    rateRemaining = if (isApi) budget.remaining() else null,
                    rateReset = if (isApi) budget.resetAt() else null,
                )
            }
            throw ApiException("Can't reach GitHub. Check your connection and try again.")
        }
    }

    /**
     * `GET /rate_limit` is documented as not consuming the REST quota. Reading it
     * before a burst replaces guesswork with GitHub's real remaining count, which
     * closes the gap where another client on the same IP spent part of the bucket.
     */
    suspend fun syncBudget(force: Boolean = false): RateSnapshot? = withContext(Dispatchers.IO) {
        val rawToken = tokenProvider()?.trim()?.takeUnless { it.isBlank() }
        if (rawToken != lastTokenSeen) {
            lastTokenSeen = rawToken
            tokenRejected = false
        }
        val token = rawToken?.takeIf { !tokenRejected }
        val authenticated = token != null
        if (!force && System.currentTimeMillis() < budget.blockedUntil()) {
            return@withContext budgetRate(authenticated)
        }
        syncLock.withLock {
            if (!force && System.currentTimeMillis() - lastSyncAt < 15_000L) {
                return@withLock budgetRate(authenticated)
            }
            val builder = Request.Builder()
                .url("https://api.github.com/rate_limit")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", USER_AGENT)
            token?.let { builder.header("Authorization", "Bearer " + it) }
            val fresh = runCatching {
                var effectiveAuth = authenticated
                var response = apiGate.withPermit {
                    pace(authenticated && budget.serverLimit() != 60)
                    client.newCall(builder.build()).execute()
                }
                if (response.code == 401 && authenticated) {
                    tokenRejected = true
                    effectiveAuth = false
                    response.close()
                    val anonymous = builder.removeHeader("Authorization").build()
                    response = apiGate.withPermit {
                        pace(false)
                        client.newCall(anonymous).execute()
                    }
                }
                response.use { result ->
                    if (!result.isSuccessful) return@use null
                    val core = JSONObject(result.body?.string().orEmpty())
                        .optJSONObject("resources")
                        ?.optJSONObject("core")
                        ?: return@use null
                    val remaining = core.optInt("remaining", -1)
                    if (remaining < 0) return@use null
                    val limit = core.optInt("limit", 0)
                    val reset = core.optLong("reset", 0L)
                    budget.observe(remaining, reset, effectiveAuth, limit)
                    RateSnapshot(limit, remaining, reset, budget.isAuthenticated(), effectiveAuth)
                }
            }.getOrNull()
            if (fresh != null) {
                lastSyncAt = System.currentTimeMillis()
                fresh
            } else {
                budgetRate(authenticated)
            }
        }
    }

    private fun budgetRate(tokenPresent: Boolean): RateSnapshot {
        val snapshot = budget.snapshot()
        return RateSnapshot(
            limit = snapshot.limit,
            remaining = snapshot.remaining ?: 0,
            resetAt = snapshot.resetAt,
            authenticated = snapshot.authenticated,
            tokenPresent = tokenPresent,
        )
    }

    /** Serialize the start of API calls and leave a gap between them. */
    private suspend fun pace(authenticated: Boolean) = paceLock.withLock {
        val now = System.currentTimeMillis()
        val wait = nextRequestAt - now
        if (wait > 0L) delay(wait)
        // After a burst warning, back off to a much wider gap instead of
        // retrying at full speed the moment the cooldown expires.
        val base = if (authenticated) 350L else 1_200L
        val interval = if (isSecondaryLimited()) base * 4 else base
        nextRequestAt = System.currentTimeMillis() + interval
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
        val response = get(
            "https://api.github.com/repos/$fullName/releases?per_page=30",
            force = force,
            ttlMs = RELEASES_TTL,
        )
        return Release.listFromJson(response.body.orEmpty()) to response
    }

    /**
     * READMEs are fetched from raw.githubusercontent.com, which does not use the
     * REST quota. That removes one API call from every app detail visit.
     */
    suspend fun readmeRaw(fullName: String, branch: String, force: Boolean = false): String? {
        val base = rawBase(fullName, branch)
        for (name in README_NAMES) {
            val response = get("$base/$name", accept = "text/plain", force = force, ttlMs = README_TTL)
            val body = response.body?.takeIf { it.isNotBlank() && !it.trimStart().startsWith("{") }
            if (response.status in 200..299 && body != null) return body
            if (response.status == 403 || response.status == 429) return null
        }
        return null
    }

    /** One recursive Git-tree call per repository gives us every image path. */
    suspend fun tree(fullName: String, branch: String, force: Boolean = false): List<String> {
        val encodedBranch = branch.split('/').joinToString("/") { encode(it) }
        val response = get(
            "https://api.github.com/repos/$fullName/git/trees/$encodedBranch?recursive=1",
            force = force,
            ttlMs = TREE_TTL,
        )
        val body = response.body ?: return emptyList()
        return runCatching {
            val tree = JSONObject(body).optJSONArray("tree") ?: JSONArray()
            (0 until tree.length()).mapNotNull { index ->
                val entry = tree.optJSONObject(index) ?: return@mapNotNull null
                if (entry.optString("type") == "blob") entry.optString("path") else null
            }
        }.getOrDefault(emptyList())
    }

    suspend fun contents(fullName: String, path: String, force: Boolean = false): List<JSONObject> {
        val clean = path.trim('/')
        val response = get(
            "https://api.github.com/repos/$fullName/contents/$clean",
            force = force,
            ttlMs = 24 * 60 * MINUTE,
        )
        val body = response.body ?: return emptyList()
        return runCatching {
            val array = JSONArray(body)
            (0 until array.length()).mapNotNull { array.optJSONObject(it) }
        }.getOrDefault(emptyList())
    }

    suspend fun contributors(fullName: String): List<Contributor> {
        val response = get(
            "https://api.github.com/repos/$fullName/contributors?per_page=12",
            ttlMs = 6 * 60 * MINUTE,
        )
        return Contributor.listFromJson(response.body.orEmpty())
    }

    suspend fun setStar(fullName: String, starred: Boolean): Boolean = withContext(Dispatchers.IO) {
        val token = tokenProvider()?.trim()?.takeUnless { it.isBlank() }
            ?: throw ApiException("Sign in with a GitHub token to star repositories.", 401)
        if (!budget.spend(true)) throw ApiException("GitHub's API budget is low. Try again after it resets.", 403)
        val request = Request.Builder()
            .url("https://api.github.com/user/starred/$fullName")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", USER_AGENT)
            .method(if (starred) "PUT" else "DELETE", "".toRequestBody("application/json".toMediaType()))
            .build()
        val response = apiGate.withPermit {
            pace(true)
            client.newCall(request).execute()
        }
        response.use { response ->
            if (!response.isSuccessful) {
                if (response.code == 403 || response.code == 429) {
                    val reset = response.header("X-RateLimit-Reset")?.toLongOrNull() ?: 0L
                    val retryAfter = response.header("Retry-After")?.toLongOrNull()
                    val wait = retryAfter ?: ((reset - System.currentTimeMillis() / 1000L).coerceAtLeast(60L))
                    budget.block(wait, response.header("X-RateLimit-Remaining")?.toIntOrNull(), reset)
                }
                throw ApiException("GitHub returned ${response.code} while updating the star.", response.code)
            }
        }
        starred
    }

    suspend fun clearHttpCache() {
        cacheDao.clear()
    }

    suspend fun isStarred(fullName: String): Boolean? {
        val token = tokenProvider()?.trim()?.takeUnless { it.isBlank() } ?: return null
        if (!budget.spend(true)) return null
        return withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("https://api.github.com/user/starred/$fullName")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", USER_AGENT)
                .build()
            runCatching {
                val response = apiGate.withPermit {
                    pace(true)
                    client.newCall(request).execute()
                }
                response.use { response ->
                if (response.code == 403 || response.code == 429) {
                    val reset = response.header("X-RateLimit-Reset")?.toLongOrNull() ?: 0L
                    val retryAfter = response.header("Retry-After")?.toLongOrNull()
                    val wait = retryAfter ?: ((reset - System.currentTimeMillis() / 1000L).coerceAtLeast(60L))
                    budget.block(wait, response.header("X-RateLimit-Remaining")?.toIntOrNull(), reset)
                }
                response.code == 204
            } }.getOrNull()
        }
    }

    private fun ttlFor(url: String): Long = when {
        url.contains("/git/trees/") -> TREE_TTL
        url.contains("/releases") -> RELEASES_TTL
        url.contains("/contributors") -> 6 * 60 * MINUTE
        url.contains("/readme") -> README_TTL
        url.contains("/users/") -> 15 * MINUTE
        url.startsWith("https://api.github.com/") -> 30 * MINUTE
        url.startsWith("https://raw.githubusercontent.com/") -> 60 * MINUTE
        else -> 30 * MINUTE
    }

    private fun rawBase(fullName: String, branch: String): String {
        val encodedBranch = branch.split('/').joinToString("/") { encode(it) }
        return "https://raw.githubusercontent.com/$fullName/$encodedBranch"
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    companion object {
        private const val MINUTE = 60_000L
        private const val USER_AGENT = "FleurStore/1.0.4 (Android)"
        // Read-heavy data is immutable enough that fresh cache is almost always
        // better than a round trip. Release and tree changes are revalidated by
        // the update worker and by explicit pull-to-refresh.
        private const val TREE_TTL = 7 * 24 * 60 * MINUTE
        private const val RELEASES_TTL = 2 * 60 * MINUTE
        private const val README_TTL = 24 * 60 * MINUTE
        private val README_NAMES = listOf("README.md", "readme.md", "README.markdown", "README.MD", "README")
    }
}