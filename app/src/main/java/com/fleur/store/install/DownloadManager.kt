package com.fleur.store.install

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.fleur.store.data.DownloadState
import com.fleur.store.data.DownloadStatus
import com.fleur.store.data.LibraryStore
import com.fleur.store.data.Release
import com.fleur.store.data.ReleaseAsset
import com.fleur.store.data.SettingsStore
import com.fleur.store.data.formatBytes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class DownloadManager(
    private val context: Context,
    private val installer: ApkInstaller,
    private val library: LibraryStore,
    private val settings: SettingsStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
    private val _states = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val states: StateFlow<Map<String, DownloadState>> = _states.asStateFlow()
    private val jobs = mutableMapOf<String, Job>()
    private val calls = mutableMapOf<String, Call>()
    private val paused = mutableSetOf<String>()
    private val cancelled = mutableSetOf<String>()
    private val serviceRunning = AtomicBoolean(false)

    fun start(
        repoFullName: String,
        packageName: String,
        release: Release,
        asset: ReleaseAsset,
        versionName: String,
    ) {
        if (jobs[repoFullName]?.isActive == true) return
        cancelled.remove(repoFullName)
        paused.remove(repoFullName)
        if (!wifiAllowed()) {
            _states.update {
                it + (repoFullName to DownloadState(
                    repoFullName = repoFullName, packageName = packageName, tagName = release.tagName,
                    assetName = asset.name, versionName = versionName, status = DownloadStatus.Failed,
                    message = "Wi-Fi only is on. Connect to Wi-Fi or change the download preference in Settings.",
                ))
            }
            return
        }
        _states.update {
            it + (repoFullName to DownloadState(
                repoFullName = repoFullName, packageName = packageName, tagName = release.tagName,
                assetName = asset.name, versionName = versionName, status = DownloadStatus.Queued,
            ))
        }
        ensureService()
        jobs[repoFullName] = scope.launch {
            download(repoFullName, packageName, release, asset, versionName)
        }
    }

    fun pause(repoFullName: String) {
        paused.add(repoFullName)
        calls[repoFullName]?.cancel()
        jobs[repoFullName]?.cancel()
        jobs.remove(repoFullName)
        _states.update { map ->
            map[repoFullName]?.let { state ->
                map + (repoFullName to state.copy(status = DownloadStatus.Paused, message = "Paused"))
            } ?: map
        }
        maybeStopService()
    }

    fun resume(repoFullName: String, requestFactory: () -> DownloadRequest?) {
        paused.remove(repoFullName)
        val request = requestFactory() ?: return
        start(request.repoFullName, request.packageName, request.release, request.asset, request.versionName)
    }

    fun cancel(repoFullName: String) {
        cancelled.add(repoFullName)
        calls[repoFullName]?.cancel()
        jobs[repoFullName]?.cancel()
        jobs.remove(repoFullName)
        _states.update { map ->
            map[repoFullName]?.let { map + (repoFullName to it.copy(status = DownloadStatus.Cancelled, message = "Cancelled")) } ?: map
        }
        maybeStopService()
    }

    fun clearFinished() {
        _states.update { map -> map.filterValues { it.status !in setOf(DownloadStatus.Cancelled, DownloadStatus.Failed) } }
    }

    fun stateFor(repoFullName: String): DownloadState? = _states.value[repoFullName]

    private suspend fun download(
        repoFullName: String,
        packageName: String,
        release: Release,
        asset: ReleaseAsset,
        versionName: String,
    ) {
        val dir = File(context.cacheDir, "apks").apply { mkdirs() }
        val safe = asset.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val part = File(dir, "$safe.part")
        val apk = File(dir, safe)
        try {
            val existing = if (part.exists()) part.length() else 0L
            val requestBuilder = Request.Builder()
                .url(asset.url)
                .header("User-Agent", "FleurStore/1.0 (Android)")
                .header("Accept", "application/octet-stream")
            if (existing > 0) requestBuilder.header("Range", "bytes=$existing-")
            val call = client.newCall(requestBuilder.build())
            calls[repoFullName] = call
            call.execute().use { response ->
                if (!response.isSuccessful) throw IllegalStateException("GitHub returned ${response.code} for this asset.")
                val code = response.code
                val contentLength = response.body?.contentLength() ?: -1L
                val total = if (code == 206) contentLength + existing else contentLength
                _states.update {
                    it + (repoFullName to DownloadState(
                        repoFullName = repoFullName, packageName = packageName, tagName = release.tagName,
                        assetName = asset.name, versionName = versionName,
                        totalBytes = total, downloadedBytes = if (code == 206) existing else 0,
                        status = DownloadStatus.Downloading,
                    ))
                }
                var written = if (code == 206) existing else 0L
                var lastUpdate = 0L
                FileOutputStream(part, code == 206).use { output ->
                    response.body?.byteStream()?.use { input ->
                        val buffer = ByteArray(128 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            written += read
                            val now = System.currentTimeMillis()
                            if (now - lastUpdate > 250) {
                                lastUpdate = now
                                _states.update { map ->
                                    map[repoFullName]?.let {
                                        map + (repoFullName to it.copy(downloadedBytes = written, totalBytes = maxOf(total, written), status = DownloadStatus.Downloading))
                                    } ?: map
                                }
                                FleurNotifications.showDownloadProgress(
                                    context, "Downloading ${asset.name}",
                                    if (total > 0) ((written * 100) / total).toInt() else 0,
                                    total <= 0,
                                )
                            }
                        }
                    }
                }
                if (part.length() <= 0) throw IllegalStateException("The download was empty.")
            }
            if (apk.exists()) apk.delete()
            if (!part.renameTo(apk)) {
                part.copyTo(apk, overwrite = true)
                part.delete()
            }
            _states.update { map ->
                map[repoFullName]?.let { map + (repoFullName to it.copy(status = DownloadStatus.Verifying, downloadedBytes = apk.length(), totalBytes = apk.length())) } ?: map
            }
            val verification = installer.verify(apk, asset.digest, packageName.takeUnless { it.isBlank() })
            when (verification) {
                is VerifyResult.Invalid -> {
                    apk.delete()
                    _states.update { map ->
                        map[repoFullName]?.let { map + (repoFullName to it.copy(status = DownloadStatus.Failed, message = verification.reason)) } ?: map
                    }
                    FleurNotifications.notifyInstallFailed(context, repoFullName.substringAfter('/'), verification.reason)
                }
                is VerifyResult.Valid -> {
                    val info = verification.info
                    _states.update { map ->
                        map[repoFullName]?.let {
                            map + (repoFullName to it.copy(
                                status = DownloadStatus.Installing,
                                packageName = info.packageName,
                                versionName = info.versionName,
                                message = "Verified · ${formatBytes(apk.length())}",
                                apkPath = apk.absolutePath,
                            ))
                        } ?: map
                    }
                    when (val start = installer.install(apk, repoFullName, info.packageName, info.versionName, info.versionCode)) {
                        InstallStart.NeedsPermission -> {
                            _states.update { map ->
                                map[repoFullName]?.let {
                                    map + (repoFullName to it.copy(
                                        status = DownloadStatus.Failed,
                                        message = "Allow Fleur Store to install unknown apps, then try again.",
                                        apkPath = apk.absolutePath,
                                    ))
                                } ?: map
                            }
                        }
                        InstallStart.Started -> Unit
                        is InstallStart.Failed -> {
                            _states.update { map ->
                                map[repoFullName]?.let { map + (repoFullName to it.copy(status = DownloadStatus.Failed, message = start.reason)) } ?: map
                            }
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            if (cancelled.contains(repoFullName)) {
                part.delete()
                _states.update { map ->
                    map[repoFullName]?.let { map + (repoFullName to it.copy(status = DownloadStatus.Cancelled, message = "Cancelled")) } ?: map
                }
            } else if (paused.contains(repoFullName)) {
                _states.update { map ->
                    map[repoFullName]?.let { map + (repoFullName to it.copy(status = DownloadStatus.Paused, message = "Paused")) } ?: map
                }
            }
        } catch (e: Exception) {
            if (cancelled.contains(repoFullName)) {
                part.delete()
                _states.update { map ->
                    map[repoFullName]?.let { map + (repoFullName to it.copy(status = DownloadStatus.Cancelled, message = "Cancelled")) } ?: map
                }
            } else if (paused.contains(repoFullName)) {
                _states.update { map ->
                    map[repoFullName]?.let { map + (repoFullName to it.copy(status = DownloadStatus.Paused, message = "Paused")) } ?: map
                }
            } else {
                _states.update { map ->
                    map[repoFullName]?.let {
                        map + (repoFullName to it.copy(status = DownloadStatus.Failed, message = e.message ?: "Download failed."))
                    } ?: map
                }
                FleurNotifications.notifyInstallFailed(context, repoFullName.substringAfter('/'), e.message ?: "Download failed.")
            }
        } finally {
            calls.remove(repoFullName)
            jobs.remove(repoFullName)
            maybeStopService()
        }
    }

    private fun wifiAllowed(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        val onWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        return !settings.settings.value.wifiOnly || onWifi
    }

    private fun ensureService() {
        if (serviceRunning.compareAndSet(false, true)) {
            val intent = Intent(context, DownloadService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                else context.startService(intent)
            }.onFailure { serviceRunning.set(false) }
        }
    }

    private fun maybeStopService() {
        if (jobs.values.none { it.isActive }) {
            serviceRunning.set(false)
            runCatching { context.stopService(Intent(context, DownloadService::class.java)) }
            FleurNotifications.hideDownloadProgress(context)
        }
    }
}

data class DownloadRequest(
    val repoFullName: String,
    val packageName: String,
    val release: Release,
    val asset: ReleaseAsset,
    val versionName: String,
)