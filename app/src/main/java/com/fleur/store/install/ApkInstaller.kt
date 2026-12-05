package com.fleur.store.install

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.util.Base64
import com.fleur.store.data.InstalledRecord
import com.fleur.store.data.LibraryStore
import java.io.File
import java.security.MessageDigest

data class ApkInfo(
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int,
    val label: String?,
    val signerSha256: String?,
)

sealed interface VerifyResult {
    data class Valid(val info: ApkInfo) : VerifyResult
    data class Invalid(val reason: String) : VerifyResult
}

sealed interface InstallStart {
    data object Started : InstallStart
    data object NeedsPermission : InstallStart
    data class Failed(val reason: String) : InstallStart
}

class ApkInstaller(
    private val context: Context,
    private val library: LibraryStore,
) {
    fun canInstall(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            context.packageManager.canRequestPackageInstalls()
        else true

    @Suppress("DEPRECATION")
    fun inspect(file: File): ApkInfo? {
        val pm = context.packageManager
        val signerFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val flags = signerFlag or PackageManager.GET_PERMISSIONS
        val info = archiveInfo(pm, file, flags) ?: return null
        info.applicationInfo?.sourceDir = file.absolutePath
        info.applicationInfo?.publicSourceDir = file.absolutePath
        val label = runCatching { pm.getApplicationLabel(info.applicationInfo!!).toString() }.getOrNull()
        val signer = runCatching { signatureBytes(info)?.let { sha256(it) } }.getOrNull()
        return ApkInfo(
            packageName = info.packageName,
            versionName = info.versionName ?: "unknown",
            versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong(),
            minSdk = info.applicationInfo?.minSdkVersion ?: 0,
            label = label,
            signerSha256 = signer,
        )
    }

    fun verify(file: File, expectedSha256: String?, expectedPackage: String?): VerifyResult {
        if (!file.exists() || file.length() == 0L) return VerifyResult.Invalid("The downloaded file is empty.")
        expectedSha256?.takeIf { it.isNotBlank() }?.let { expected ->
            val actual = fileSha256(file)
            val clean = expected.removePrefix("sha256:").lowercase()
            if (!actual.equals(clean, ignoreCase = true)) {
                return VerifyResult.Invalid("Checksum mismatch. The file may have been tampered with, so it was not installed.")
            }
        }
        val info = inspect(file) ?: return VerifyResult.Invalid("This file is not a readable Android package.")
        if (info.minSdk > Build.VERSION.SDK_INT) {
            return VerifyResult.Invalid("This build needs Android API ${info.minSdk} or newer.")
        }
        if (expectedPackage != null && info.packageName != expectedPackage) {
            return VerifyResult.Invalid("Package name mismatch: the APK is ${info.packageName}.")
        }
        val installed = installedSigner(info.packageName)
        if (installed != null && info.signerSha256 != null && !installed.equals(info.signerSha256, true)) {
            return VerifyResult.Invalid(
                "This update is signed with a different key than the installed app. For your safety it was blocked.",
            )
        }
        return VerifyResult.Valid(info)
    }

    fun install(
        file: File,
        repoFullName: String,
        packageName: String,
        versionName: String,
        versionCode: Long,
    ): InstallStart {
        if (!canInstall()) return InstallStart.NeedsPermission
        return try {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(packageName)
            }
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, file.length()).use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                    session.fsync(out)
                }
                val intent = Intent(context, InstallReceiver::class.java).apply {
                    setPackage(context.packageName)
                    putExtra(EXTRA_REPO, repoFullName)
                    putExtra(EXTRA_PACKAGE, packageName)
                    putExtra(EXTRA_VERSION_NAME, versionName)
                    putExtra(EXTRA_VERSION_CODE, versionCode)
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                val pending = PendingIntent.getBroadcast(context, sessionId, intent, flags)
                session.commit(pending.intentSender)
            }
            InstallStart.Started
        } catch (e: Exception) {
            InstallStart.Failed(e.message ?: "The installer could not start.")
        }
    }

    fun launch(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun isInstalled(packageName: String): Boolean = runCatching {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    }.getOrDefault(false)

    private fun installedSigner(packageName: String): String? = runCatching {
        val info = installedPackageInfo(context.packageManager, packageName) ?: return@runCatching null
        signatureBytes(info)?.let { sha256(it) }
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun archiveInfo(pm: PackageManager, file: File, flags: Int): android.content.pm.PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageArchiveInfo(file.absolutePath, flags)
        }

    @Suppress("DEPRECATION")
    private fun installedPackageInfo(pm: PackageManager, packageName: String): android.content.pm.PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flag.toLong()))
        } else {
            val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            pm.getPackageInfo(packageName, flag)
        }

    @Suppress("DEPRECATION")
    private fun signatureBytes(info: android.content.pm.PackageInfo): ByteArray? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
        } else {
            info.signatures?.firstOrNull()?.toByteArray()
        }

    private fun fileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    companion object {
        const val EXTRA_REPO = "repo"
        const val EXTRA_PACKAGE = "package"
        const val EXTRA_VERSION_NAME = "versionName"
        const val EXTRA_VERSION_CODE = "versionCode"
    }
}