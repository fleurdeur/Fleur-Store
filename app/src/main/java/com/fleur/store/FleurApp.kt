package com.fleur.store

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import com.fleur.store.data.AppContainer
import com.fleur.store.install.FleurNotifications
import com.fleur.store.work.UpdateWorker
import okio.Path.Companion.toOkioPath

class FleurApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        FleurNotifications.createChannels(this)
        SingletonImageLoader.setSafe(::buildImageLoader)
        val settings = container.settings.settings.value
        if (settings.autoUpdate) UpdateWorker.schedule(this, settings.updateHours)
    }

    private fun buildImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .crossfade(true)
            .components { add(SvgDecoder.Factory()) }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            }
            .build()
}