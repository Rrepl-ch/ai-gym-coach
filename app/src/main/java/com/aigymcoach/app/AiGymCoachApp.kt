package com.aigymcoach.app

import android.app.Application
import android.os.Build
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.aigymcoach.app.core.launcher.AppLauncherIconManager
import com.aigymcoach.app.data.sync.SyncQueueWorker
import com.aigymcoach.app.di.appModule
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class AiGymCoachApp : Application(), ImageLoaderFactory {

    private val iconManager: AppLauncherIconManager by inject()

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@AiGymCoachApp)
            modules(appModule)
        }

        // Safely apply any deferred launcher icon swap when app moves to background
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    iconManager.applyPendingIfAny()
                }
            },
        )

        SyncQueueWorker.enqueue(this)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components {
            if (Build.VERSION.SDK_INT >= 28) {
                add(ImageDecoderDecoder.Factory())
            } else {
                add(GifDecoder.Factory())
            }
        }
        .crossfade(true)
        .build()
}
