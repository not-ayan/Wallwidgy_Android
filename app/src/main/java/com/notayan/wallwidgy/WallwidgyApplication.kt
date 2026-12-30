package com.notayan.wallwidgy

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.notayan.wallwidgy.network.NetworkModule

class WallwidgyApplication : Application(), Configuration.Provider, ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        com.notayan.wallwidgy.diagnostics.CrashReporter.install(this)
        com.notayan.wallwidgy.ui.theme.AppIconManager.syncSeasonalDefaultIfUnset(this)
        NetworkModule.init(this)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun newImageLoader(): ImageLoader {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRamDevice = activityManager?.isLowRamDevice == true ||
            Runtime.getRuntime().maxMemory() <= 256L * 1024L * 1024L

        return ImageLoader.Builder(this)
            .okHttpClient { NetworkModule.okHttpClient.newBuilder().cache(null).build() }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (isLowRamDevice) 0.20 else 0.28)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_cache"))
                    .maxSizeBytes(if (isLowRamDevice) 128L * 1024L * 1024L else 200L * 1024L * 1024L)
                    .build()
            }
            .bitmapFactoryMaxParallelism(if (isLowRamDevice) 2 else 4)
            .respectCacheHeaders(false)
            .allowHardware(!isLowRamDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }
}
