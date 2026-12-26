package com.kairoplay.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.ImageDecoderDecoder
import com.kairoplay.app.billing.isInstalledFromPlay
import com.kairoplay.app.di.AppContainer
import com.kairoplay.app.notify.EpisodeCheckScheduler
import com.kairoplay.app.notify.EpisodeNotifier

class KairoPlayApp : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components { add(ImageDecoderDecoder.Factory()) }
        .build()


    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Versi dari Google Play: hubungkan Billing lebih awal agar pembelian tertunda langsung diproses.
        if (isInstalledFromPlay(this)) container.playBilling.connect()
        EpisodeNotifier.ensureChannel(this)
        EpisodeCheckScheduler.schedulePeriodic(this)
    }
}
