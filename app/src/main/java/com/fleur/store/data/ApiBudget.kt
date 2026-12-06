package com.fleur.store.data

import android.content.Context
import android.content.SharedPreferences

data class BudgetSnapshot(
    val remaining: Int?,
    val resetAt: Long,
    val blockedUntil: Long,
    val limit: Int,
    val authenticated: Boolean,
)

/**
 * Tracks the GitHub REST quota reported by response headers and persists it across
 * launches. Requests are admitted only while there is a safety reserve left, so the
 * app backs off *before* GitHub turns a request into a 403.
 *
 * GitHub only reports a header after a request is made, so this is a guard rail,
 * not a way to create quota. A token raises the bucket to 5,000 requests/hour.
 */
class ApiBudget(
    private val prefs: SharedPreferences,
    private val clock: () -> Long,
) {
    constructor(context: Context) : this(
        context.getSharedPreferences("fleur_api_budget", Context.MODE_PRIVATE),
        { System.currentTimeMillis() / 1000L },
    )

    private val lock = Any()

    private var remaining: Int? = prefs.getInt(KEY_REMAINING, UNKNOWN).takeIf { it >= 0 }
    private var resetAt: Long = prefs.getLong(KEY_RESET, 0L)
    private var blockedUntil: Long = prefs.getLong(KEY_BLOCKED, 0L)
    private var lastAuthenticated: Boolean = prefs.getBoolean(KEY_AUTHENTICATED, false)
    private var serverLimit: Int = prefs.getInt(KEY_LIMIT, 0)

    fun spend(authenticated: Boolean): Boolean = synchronized(lock) {
        val now = nowSeconds()
        rolloverLocked(now)
        if (now < blockedUntil) return@synchronized false
        val effective = effectiveAuth(authenticated)
        if (!allowedLocked(effective)) return@synchronized false
        remaining = when {
            remaining == null -> if (effective) 4_999 else 59
            else -> ((remaining ?: 0) - 1).coerceAtLeast(0)
        }
        lastAuthenticated = effective
        persistLocked()
        true
    }

    fun observe(remaining: Int?, reset: Long, authenticated: Boolean, limit: Int = 0) = synchronized(lock) {
        if (limit > 0) serverLimit = limit
        val effective = effectiveAuth(authenticated)
        val now = nowSeconds()
        // A persisted window can end before this response arrives. Clear it first,
        // then trust the headers from the request that just completed.
        if (resetAt > 0 && now >= resetAt) {
            this.remaining = null
            resetAt = 0L
            blockedUntil = 0L
        }
        if (reset > 0) resetAt = reset
        if (remaining != null) {
            this.remaining = remaining.coerceAtLeast(0)
        } else if (this.remaining == null) {
            this.remaining = if (effective) 4_999 else 59
        }
        // GitHub normally sends X-RateLimit-Reset. If it ever omits it while the
        // bucket is empty, avoid believing the bucket is empty forever.
        if (reset <= 0 && this.remaining == 0) {
            resetAt = now + 3_600L
            blockedUntil = resetAt
        }
        lastAuthenticated = effective
        persistLocked()
    }

    fun block(seconds: Long, remaining: Int? = null, reset: Long = 0L) = synchronized(lock) {
        val now = nowSeconds()
        val wait = seconds.coerceAtLeast(1L)
        blockedUntil = now + wait
        if (remaining != null) this.remaining = remaining.coerceAtLeast(0)
        // If a reset header is missing, the block itself is the recovery point,
        // otherwise a stale zero would keep the app offline after the block ends.
        resetAt = if (reset > 0) reset else now + wait
        persistLocked()
    }

    fun remaining(): Int? = synchronized(lock) {
        rolloverLocked(nowSeconds())
        remaining
    }

    fun resetAt(): Long = synchronized(lock) {
        rolloverLocked(nowSeconds())
        resetAt
    }

    fun blockedUntil(): Long = synchronized(lock) { blockedUntil }

    /** 60 for anonymous, 5,000 for a real token. Zero means not learned yet. */
    fun serverLimit(): Int = synchronized(lock) { serverLimit }

    fun isAuthenticated(): Boolean = synchronized(lock) { lastAuthenticated }

    fun snapshot(): BudgetSnapshot = synchronized(lock) {
        rolloverLocked(nowSeconds())
        BudgetSnapshot(
            remaining = remaining,
            resetAt = resetAt,
            blockedUntil = blockedUntil,
            limit = serverLimit,
            authenticated = lastAuthenticated,
        )
    }

    /** A token that GitHub still reports as a 60-call anonymous bucket is not usable. */
    private fun effectiveAuth(tokenPresent: Boolean): Boolean =
        tokenPresent && (serverLimit <= 0 || serverLimit > 60)

    private fun allowedLocked(authenticated: Boolean): Boolean {
        if (authenticated != lastAuthenticated) {
            // A token and an anonymous session use separate GitHub buckets.
            remaining = null
            blockedUntil = 0L
        }
        val rem = remaining ?: return true
        return rem > reserve(authenticated)
    }

    private fun nowSeconds(): Long = clock()

    private fun rolloverLocked(now: Long) {
        if (resetAt > 0 && now >= resetAt) {
            remaining = null
            resetAt = 0L
            blockedUntil = 0L
            persistLocked()
        }
    }

    private fun persistLocked() {
        prefs.edit()
            .putInt(KEY_REMAINING, remaining ?: UNKNOWN)
            .putLong(KEY_RESET, resetAt)
            .putLong(KEY_BLOCKED, blockedUntil)
            .putBoolean(KEY_AUTHENTICATED, lastAuthenticated)
            .putInt(KEY_LIMIT, serverLimit)
            .apply()
    }

    companion object {
        private const val KEY_REMAINING = "remaining"
        private const val KEY_RESET = "reset"
        private const val KEY_BLOCKED = "blocked"
        private const val KEY_AUTHENTICATED = "authenticated"
        private const val KEY_LIMIT = "server_limit"
        private const val UNKNOWN = -1

        /** Keep enough calls for starring, details or a final refresh. */
        private fun reserve(authenticated: Boolean): Int = if (authenticated) 40 else 5

    }
}