package eu.kanade.tachiyomi.network

import android.content.Context
import okhttp3.OkHttpClient

open class NetworkHelper(val context: Context) {
    open val client: OkHttpClient = OkHttpClient.Builder().build()
    open val cloudflareClient: OkHttpClient = client

    open fun defaultUserAgentProvider(): String {
        return "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    }
}
