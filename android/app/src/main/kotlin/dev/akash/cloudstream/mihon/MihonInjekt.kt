package dev.akash.cloudstream.mihon

import android.app.Application
import eu.kanade.tachiyomi.network.NetworkHelper
import okhttp3.OkHttpClient
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.InjektModule
import uy.kohesive.injekt.api.InjektRegistrar
import uy.kohesive.injekt.api.addSingleton
import uy.kohesive.injekt.api.addSingletonFactory
import java.util.concurrent.TimeUnit

class MihonNetworkHelper(context: Application) : NetworkHelper(context) {
    override val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(2, TimeUnit.MINUTES)
        .build()

    override val cloudflareClient: OkHttpClient = client
}

object MihonInjekt {
    @Volatile
    private var initialized = false

    fun init(app: Application) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            Injekt.importModule(object : InjektModule {
                override fun InjektRegistrar.registerInjectables() {
                    addSingleton(app)
                    addSingletonFactory<NetworkHelper> { MihonNetworkHelper(app) }
                }
            })
            initialized = true
        }
    }
}
