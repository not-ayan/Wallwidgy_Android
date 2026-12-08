package com.notayan.wallwidgy

import android.app.Application
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.notayan.wallwidgy.network.NetworkModule

class WallwidgyApplication : Application(), Configuration.Provider, ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        NetworkModule.init(this)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient { NetworkModule.okHttpClient.newBuilder().cache(null).build() }
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizePercent(0.28)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("coil_cache"))
                .maxSizeBytes(150L * 1024L * 1024L)
                .build()
        }
        .bitmapFactoryMaxParallelism(2)
        .respectCacheHeaders(false)
        .allowRgb565(true)
        .crossfade(false)
        .build()
}
