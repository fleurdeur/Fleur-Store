package com.fleur.store.install

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast
import com.fleur.store.FleurApp
import com.fleur.store.data.InstalledRecord

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val packageName = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)
        val repo = intent.getStringExtra(ApkInstaller.EXTRA_REPO)
        val versionName = intent.getStringExtra(ApkInstaller.EXTRA_VERSION_NAME).orEmpty()
        val versionCode = intent.getLongExtra(ApkInstaller.EXTRA_VERSION_CODE, 0)
        val app = (context.applicationContext as? FleurApp)?.container
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirmation = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                confirmation?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(confirmation) }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                if (app != null && repo != null && packageName != null) {
                    app.library.markInstalled(
                        InstalledRecord(
                            repoFullName = repo,
                            packageName = packageName,
                            versionName = versionName,
                            versionCode = versionCode,
                            installedAt = System.currentTimeMillis(),
                        ),
                    )
                }
                Toast.makeText(context, "Installed ${packageName ?: "app"}", Toast.LENGTH_SHORT).show()
                FleurNotifications.notifyInstalled(context, repo?.substringAfter('/') ?: "App", versionName)
            }
            else -> {
                val reason = when (status) {
                    PackageInstaller.STATUS_FAILURE_ABORTED -> "Installation cancelled."
                    PackageInstaller.STATUS_FAILURE_BLOCKED -> "Installation blocked by the system."
                    PackageInstaller.STATUS_FAILURE_CONFLICT -> "This package conflicts with an installed app."
                    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "This build is incompatible with your device."
                    PackageInstaller.STATUS_FAILURE_INVALID -> "The APK is invalid."
                    PackageInstaller.STATUS_FAILURE_STORAGE -> "Not enough storage to install this app."
                    else -> message ?: "Installation failed."
                }
                FleurNotifications.notifyInstallFailed(context, repo?.substringAfter('/') ?: "App", reason)
                Toast.makeText(context, reason, Toast.LENGTH_LONG).show()
            }
        }
    }
}