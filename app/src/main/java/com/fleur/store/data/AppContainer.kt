package com.fleur.store.data

import android.content.Context
import com.fleur.store.install.ApkInstaller
import com.fleur.store.install.DownloadManager

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val settings = SettingsStore(appContext)
    val tokens = SecureTokenStore(appContext)
    val library = LibraryStore(appContext)
    val database by lazy { FleurDatabase.build(appContext) }
    val budget by lazy { ApiBudget(appContext) }
    val api by lazy { GitHubApi(database.cacheDao(), { tokens.token() }, budget) }
    val repository by lazy { StoreRepository(appContext, api, settings, library) }
    val installer by lazy { ApkInstaller(appContext, library) }
    val downloads by lazy { DownloadManager(appContext, installer, library, settings) }
}