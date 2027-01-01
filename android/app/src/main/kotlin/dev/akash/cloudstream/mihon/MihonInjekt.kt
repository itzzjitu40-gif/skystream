package dev.akash.cloudstream.mihon

import android.app.Application
import android.content.Context
import eu.kanade.tachiyomi.network.NetworkHelper
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.InjektModule
import uy.kohesive.injekt.api.InjektRegistrar

object MihonInjekt {
    @Volatile
    private var initialized = false

    fun init(app: Application) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            Injekt.importModule(object : InjektModule {
                override fun InjektRegistrar.registerInjectables() {
                    addSingleton(Application::class.java, app)
                    addSingleton(Context::class.java, app)
                    addSingletonFactory(NetworkHelper::class.java) { NetworkHelper(app) }
                }
            })
            initialized = true
        }
    }
}
